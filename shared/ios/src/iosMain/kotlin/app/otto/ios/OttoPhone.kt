package app.otto.ios

import app.otto.backend.BackendRegistration
import app.otto.backend.BackendTalkLedger
import app.otto.backend.BackendTranscriptUploads
import app.otto.backend.BackendVehicleKnowledge
import app.otto.backend.BackendVoiceKeys
import app.otto.backend.BearerCalls
import app.otto.backend.InstallToken
import app.otto.backend.NoBackendKnowledge
import app.otto.backend.NoTranscriptServer
import app.otto.backend.Platform
import app.otto.backend.TokenStore
import app.otto.gemini.GeminiCallDistiller
import app.otto.gemini.GeminiLanguageModel
import app.otto.gemini.GeminiPreconnect
import app.otto.gemini.GeminiRoute
import app.otto.gemini.GeminiSpeechToText
import app.otto.gemini.GeminiSpeechWire
import app.otto.gemini.GeminiTextRequest
import app.otto.gemini.GeminiTextToSpeech
import app.otto.gemini.LiveTranscribeWire
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.voice.AudioMode
import app.otto.voice.CallAudio
import app.otto.voice.CallCar
import app.otto.voice.CallHistory
import app.otto.voice.CallLog
import app.otto.voice.CallMemory
import app.otto.voice.CallSave
import app.otto.voice.CardDeck
import app.otto.voice.ClipSets
import app.otto.voice.CurrentCall
import app.otto.voice.DeleteOutcome
import app.otto.voice.DirectStack
import app.otto.voice.DistillJob
import app.otto.voice.FixedClips
import app.otto.voice.HomeWarmUp
import app.otto.voice.KnownCars
import app.otto.voice.MemoryBook
import app.otto.voice.OttoCall
import app.otto.voice.PastCallEdits
import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect
import app.otto.voice.StoredCallMemory
import app.otto.voice.TranscriptUploader
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voice.demo.DemoLanguageModel
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.NoCallMemory
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import app.otto.voice.demo.SilentTextToSpeech
import app.otto.voice.turn.SileroVoiceActivity
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale

class OttoPhone(backendUrl: String, private val tokens: TokenStore, onnx: OnnxModels) {
    private val log = VoiceLog { println("Otto/Voice $it") }
    private val http = FoundationHttp()
    private val backendCalls = FoundationCalls(http)
    private val route = backendUrl.takeIf { it.isNotBlank() }?.let { GeminiRoute.ViaBackend(it) }
    private val install = backendUrl.takeIf { it.isNotBlank() }?.let { InstallToken(tokens, BackendRegistration(backendCalls, it)) }
    private val knowledge: VehicleKnowledge = install?.let { BackendVehicleKnowledge(BearerCalls(backendCalls, it), backendUrl) } ?: NoBackendKnowledge
    private val direct = install?.let { PhoneDirectVoice(http, BackendVoiceKeys(BearerCalls(backendCalls, it), backendUrl), log) }
    private val directVoiceChoice = DefaultsDirectVoice()
    private val calls = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val talkLedger = install?.let { BackendTalkLedger(BearerCalls(backendCalls, it), backendUrl, calls, log) }
    private val turnModels by lazy { TurnModels(NativeTurnModels(onnx), calls) }
    private val homeWarmUp = HomeWarmUp(homePreconnect(), calls, TimeSource.Monotonic, log)
    private val screen = MainScope()
    private val clipSets by lazy { ClipSets({ FixedClips.load(BundleClipFiles(it), log) }, Random.Default) }
    private val units = Units.ofRegion(NSLocale.currentLocale.countryCode.orEmpty())
    private val history = PhoneFolder.unbackedUp(PAST_CALLS).let { CallHistory(FoundationTextFile(it, "calls.json"), FoundationUnreadableCopy(it, UNREADABLE), Clock.System::now, log) }
    private val remembering = DefaultsRemembers()
    private val memory: CallMemory = storedMemory() ?: NoCallMemory
    private val helping = DefaultsHelpImprove()
    private val uploads = install?.let { BackendTranscriptUploads(backendCalls, it, backendUrl, appVersion(), Platform.Iphone) } ?: NoTranscriptServer
    private val uploader = TranscriptUploader(history, uploads, helping.on, log)
    private val pastCalls = PastCallEdits(history, uploader, memory, screen)
    private val current = CurrentCall(
        calls,
        ::newCall,
        log,
        forgetLeftoverShot = {},
        keep = { if (history.keep(it) == CallSave.Saved) memory.kept(it) },
        now = Clock.System::now,
        training = { helping.on.value },
    )

    val garage = PhoneGarage(screen, current.calling, units, memory::forgetCar, FoundationVinDecoder(http), DebugLog { topic, message -> println("${topic.tag} $message") })

    private val callBluetooth = CallBluetooth(garage.radio, garage.bluetooth, garage.setupRetry, current, log)

    val demoVoice: Boolean = route == null

    val remembers: Boolean get() = remembering.on.value

    val helpsImprove: Boolean get() = helping.on.value

    val offersDirectVoice: Boolean = direct != null

    val directVoice: Boolean get() = directVoiceChoice.on

    val directStack: DirectStack get() = directVoiceChoice.stack

    init {
        memory.start()
        if (install != null) calls.launch { uploader.run() }
        screen.launch { callBluetooth.run() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun watch(onChange: (CallView?) -> Unit): CallWatch = CallWatch(
        screen.launch {
            current.call
                .flatMapLatest { call -> call?.let(::views) ?: flowOf(null) }
                .collect { onChange(it) }
        },
    )

    fun start(mode: AudioMode) = startOn(mode, garage.callCar())

    fun checkOnly(mode: AudioMode) = garage.notMine { car -> startOn(mode, car) }

    fun hangUp() = current.close()

    fun type(text: String) {
        current.call.value?.type(text)
    }

    fun switchTo(mode: AudioMode) {
        current.call.value?.switchTo(mode)
    }

    fun mute(on: Boolean) {
        current.call.value?.mute(on)
    }

    fun remember(on: Boolean) = remembering.choose(on)

    fun helpImprove(on: Boolean) = helping.choose(on)

    fun deleteUploads(onDone: (DeleteOutcome) -> Unit) {
        screen.launch { onDone(uploader.deleteUploaded()) }
    }

    fun useDirectVoice(on: Boolean) = directVoiceChoice.choose(on)

    fun useDirectStack(stack: DirectStack) = directVoiceChoice.choose(stack)

    fun homeShown() = homeWarmUp.homeShown()

    fun openMemory(onChange: (MemoryPageView) -> Unit): OpenMemory = OpenMemory(memory, remembering.on, garage.carNames, screenChild(), onChange)

    fun openPastCalls(onChange: (PastCallsPageView) -> Unit): OpenPastCalls = OpenPastCalls(pastCalls, screenChild(), onChange)

    private fun startOn(mode: AudioMode, car: CallCar) {
        if (current.onACall) return
        callBluetooth.newCall()
        screen.launch {
            install?.let { registered(it) }
            current.start(mode, car)
        }
    }

    private fun screenChild(): CoroutineScope = CoroutineScope(screen.coroutineContext + SupervisorJob(screen.coroutineContext[Job]))

    private fun views(call: OttoCall): Flow<CallView> =
        combine(call.state, call.transcript, call.mode, call.muted, call.voiceMode) { state, lines, mode, muted, voiceMode ->
            { deck: CardDeck -> CallView(state, lines.map(::CallLine), mode, muted, voiceMode, DeckView(deck)) }
        }.combine(call.deck) { view, deck -> view(deck) }

    private suspend fun registered(install: InstallToken) {
        try {
            install.value()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.write("install registration failed: ${e.message}")
        }
    }

    private fun newCall(mode: AudioMode, car: CallCar): OttoCall {
        val callLog = CallLog(log)
        val vendors = vendors(callLog)
        val clips = clipSets.of(vendors.clips)
        val graph = CallAudioGraph(callLog)
        val audio = CallAudio(AvAudioMicrophone(graph, callLog), AvAudioSpeaker(graph, clips.sounds), AvAudioRouting(callLog))
        return OttoCall(mode, audio, vendors, clips.picker, garage.carTools, garage.guestReads, knowledge, memory.recall, callLog, TimeZone::currentSystemDefault, start = car, choice = garage.choice, intro = garage.intro, names = garage.names)
    }

    private fun storedMemory(): CallMemory? {
        val via = route ?: return null
        val token = install ?: return null
        val folder = PhoneFolder.unbackedUp(MEMORY)
        val book = MemoryBook(FoundationTextFile(folder, "memory.json"), FoundationUnreadableCopy(folder, UNREADABLE), Clock.System::now, log)
        val distiller = GeminiCallDistiller(FoundationGeminiStream(http, via, token, log), log)
        val knownCars = KnownCars { garage.knownCars.has(it) }
        val distil = DistillJob(book, history, distiller, knownCars, { current.onACall }, log, garage.names)
        return StoredCallMemory(book, distil, knownCars, remembering.on, calls, log)
    }

    private fun vendors(callLog: VoiceLog): VoiceVendors {
        val via = route
        val token = install
        if (via == null || token == null) {
            callLog.write("DEMO VOICE: this build has no OTTO_BACKEND_URL, so Otto hears and speaks through the demo vendors")
            return VoiceVendors(DemoSpeechToText(), DemoLanguageModel(), SilentTextToSpeech(), SileroVoiceActivity(turnModels.silero), SmartTurnEnd(turnModels.smartTurn), NoConsultant, NoFeedbackBox)
        }
        callLog.write("voice route=backend")
        val stack = directVoiceChoice.stackIfOn()
        if (direct != null && talkLedger != null && stack != null) return direct.vendors(stack, talkLedger, turnModels, calls, callLog)
        callLog.write("voice vendors stt=${LiveTranscribeWire.MODEL} model=${GeminiTextRequest.MODEL} tts=${GeminiSpeechWire.MODEL} route=relay")
        val stream = FoundationGeminiStream(http, via, token, callLog)
        val speechToText = GeminiSpeechToText(FoundationLiveSockets(http, callLog).viaRelay(via, tokens), calls, TimeSource.Monotonic, callLog)
        return VoiceVendors(speechToText, GeminiLanguageModel(stream), GeminiTextToSpeech(stream, calls, callLog), SileroVoiceActivity(turnModels.silero), SmartTurnEnd(turnModels.smartTurn), NoConsultant, NoFeedbackBox)
    }

    private fun homePreconnect(): SpeechPreconnect {
        val via = route ?: return SpeechPreconnect { Preconnect.Skipped(DEMO_VOICE) }
        val token = install ?: return SpeechPreconnect { Preconnect.Skipped(DEMO_VOICE) }
        val relay = GeminiPreconnect(FoundationGeminiStream(http, via, token, log)) { token.stored() != null }
        return SpeechPreconnect { directVoiceChoice.stackIfOn()?.let { stack -> direct?.preconnect(stack)?.preconnect() } ?: relay.preconnect() }
    }

    private fun appVersion(): String = checkNotNull(NSBundle.mainBundle.objectForInfoDictionaryKey(VERSION_KEY) as? String) { "the app bundle has no $VERSION_KEY" }

    private companion object {
        const val VERSION_KEY = "CFBundleShortVersionString"
        const val PAST_CALLS = "past-calls"
        const val MEMORY = "memory"
        const val UNREADABLE = "unreadable.json"
        const val DEMO_VOICE = "demo_voice"
    }
}
