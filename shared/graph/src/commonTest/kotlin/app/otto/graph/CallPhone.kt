package app.otto.graph

import app.otto.backend.NoPushServer
import app.otto.garage.CarLeftover
import app.otto.garage.NearbyAdapter
import app.otto.garage.OutcomeUploads
import app.otto.garage.PendingLog
import app.otto.garage.VinDecode
import app.otto.model.CarId
import app.otto.garage.VinDecoder
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.voice.AppSwitch
import app.otto.voice.AudioMode
import app.otto.voice.AudioRouting
import app.otto.voice.CallAudio
import app.otto.voice.CallLog
import app.otto.voice.Clip
import app.otto.voice.ClipPicker
import app.otto.voice.KnowledgeLookup
import app.otto.voice.LanguageModel
import app.otto.voice.Microphone
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoTool
import app.otto.voice.OttoVoice
import app.otto.voice.ReplyAudio
import app.otto.voice.SettingChange
import app.otto.voice.Speaker
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceSetting
import app.otto.voice.VoiceVendors
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoReportServer
import app.otto.voice.demo.PlaceholderClips
import app.otto.voice.demo.SilentTextToSpeech
import app.otto.voicetest.FakePhoneSetup
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
internal class CallPhone(
    private val test: TestScope,
    plugged: FakeCar,
    vinDecoder: VinDecoder = VinDecoder { VinDecode.UnknownVin },
    knowledge: VehicleKnowledge = VehicleKnowledge { KnowledgeLookup.NotMatched },
    memory: MemoryFiles? = null,
    outcomes: OutcomeUploads? = null,
) {
    private val adapter = NearbyAdapter("00:11", "OBDLink CX")
    private val dongle = OneDongle(plugged)
    private val model = AskedModel()
    val photosRemoved = mutableListOf<CarId>()
    val remembers = MutableStateFlow(true)
    val helpImprove = MutableStateFlow(true)
    val changes = mutableListOf<SettingChange>()

    val voice = VoiceSetting(FakePickedVoice(), setOf("US"), OttoVoice.entries)

    val graph = OttoGraph(
        GraphScopes(screen = test.backgroundScope, calls = test.backgroundScope, work = test.backgroundScope),
        PhoneFiles(Text(), {}, Text(), Drives(), Calls(), Unreadable(), memory, Text(), Text()),
        dongle,
        FakePhoneSetup(),
        OTTO_VERSION,
        vinDecoder,
        BackendPorts(outcomes != null, CountedUploads(), outcomes ?: OutcomeUploads { _ -> error("no outcome is due in these tests") }, CountedLogs(), NoReportServer, NoPushServer, knowledge),
        UserSwitches(remembers, helpImprove, MutableStateFlow(true), MutableStateFlow(true), voice) { change ->
            changes += change
            if (change is SettingChange.Switched && change.switch == AppSwitch.Remembers) remembers.value = change.on
            if (change is SettingChange.Voice) voice.choose(change.voice)
        },
        MutableStateFlow(true),
        MutableStateFlow(true),
        { Units.Metric },
        { mode, car, parts ->
            val vendors = VoiceVendors(DemoSpeechToText(), model, SilentTextToSpeech(), { 0f }, { 0f }, NoConsultant)
            parts.call(mode, CallAudio(Microphone { emptyFlow() }, QuietSpeaker, AnyRoute), vendors, ClipPicker(PlaceholderClips, Random(1)), knowledge, CallLog(VoiceLog {}), car)
        },
        forgetLeftoverShot = {},
        carFiles = mapOf(CarLeftover.Photo to { car -> photosRemoved += car }),
        DebugLog.Off,
        PendingLog(),
        VoiceLog {},
    )

    suspend fun connect() {
        graph.carWatch.use(adapter)
        wait(10.seconds)
    }

    fun moveDongleTo(car: FakeCar) {
        dongle.moveTo(car)
        wait(30.seconds)
    }

    fun call() {
        graph.currentCall.start(AudioMode.ChatOnly, graph.callCar())
        wait(20.seconds)
    }

    fun hangUp() {
        graph.currentCall.end()
        wait(20.seconds)
    }

    fun ask(words: String): ModelRequest {
        checkNotNull(graph.currentCall.call.value) { "no call is up" }.type(words)
        wait(10.seconds)
        return model.asked.last()
    }

    fun toolAnswer(tool: OttoTool, vararg arguments: Pair<String, String>, saying: String = "Check the car."): String {
        model.nextTool = ModelEvent.ToolCall(tool.toolName, arguments.toMap())
        return ask(saying).conversation.filterIsInstance<ModelMessage.ToolAnswered>().last().result
    }

    fun askForTool(tool: OttoTool, saying: String) {
        model.nextTool = ModelEvent.ToolCall(tool.toolName, emptyMap())
        ask(saying)
    }

    fun wait(time: Duration) {
        test.advanceTimeBy(time)
        test.runCurrent()
    }
}

internal const val OTTO_VERSION = "0.9.0"

private class AskedModel : LanguageModel {
    val asked = mutableListOf<ModelRequest>()
    var nextTool: ModelEvent.ToolCall? = null

    override suspend fun warmUp() = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
        asked += request
        val tool = nextTool
        nextTool = null
        emit(tool ?: ModelEvent.Text("All right."))
    }
}

private object QuietSpeaker : Speaker {
    override val playing = false

    override val untilQuiet: Duration = Duration.ZERO

    override fun play(clip: Clip) = Unit

    override fun play(audio: ReplyAudio) = Unit

    override fun volume(share: Float) = Unit

    override fun stop() = Unit
}

private object AnyRoute : AudioRouting {
    override fun route(mode: AudioMode) = true

    override fun release() = Unit
}
