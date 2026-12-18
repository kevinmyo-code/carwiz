package app.otto.voice

import ai.onnxruntime.OrtSession
import android.content.Context
import app.otto.BuildConfig
import app.otto.backend.BackendConsultant
import app.otto.backend.BackendFeedbackBox
import app.otto.backend.BackendInstallRemoval
import app.otto.backend.BackendRefused
import app.otto.backend.BackendRegistration
import app.otto.backend.BackendTranscriptUploads
import app.otto.backend.BackendVehicleKnowledge
import app.otto.backend.InstallBearer
import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.backend.KeystoreCipher
import app.otto.backend.NoBackendKnowledge
import app.otto.backend.NoTranscriptServer
import app.otto.backend.OkHttpCalls
import app.otto.backend.Platform
import app.otto.backend.PrefsTokenStore
import app.otto.backend.Registration
import app.otto.gemini.GeminiCallDistiller
import app.otto.gemini.GeminiLanguageModel
import app.otto.gemini.GeminiPreconnect
import app.otto.gemini.GeminiRoute
import app.otto.gemini.GeminiSpeechToText
import app.otto.gemini.GeminiSpeechWire
import app.otto.gemini.GeminiTextRequest
import app.otto.gemini.GeminiTextToSpeech
import app.otto.gemini.LiveTranscribeWire
import app.otto.gemini.OkHttpGeminiStream
import app.otto.gemini.OkHttpLiveSockets
import app.otto.voice.demo.DemoLanguageModel
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import app.otto.voice.demo.SilentTextToSpeech
import app.otto.voice.onnx.SileroVoiceActivity
import app.otto.voice.onnx.SmartTurnEnd
import app.otto.voice.onnx.TurnModels
import java.util.concurrent.TimeUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.Dispatcher
import okhttp3.OkHttpClient

class VendorWiring(private val route: GeminiRoute?, private val directStack: () -> DirectStack?) {
    private companion object {
        const val CONNECT_TIMEOUT_S = 10L
        const val READ_TIMEOUT_S = 30L
        const val INSTALL_PREFS = "install"
        const val DEMO_VOICE = "demo_voice"
        const val NO_ROUTE = "this build has no Gemini route"
    }

    val demoVoice: Boolean = route == null

    val uploadsTranscripts: Boolean = route is GeminiRoute.ViaBackend

    val offersDirectVoice: Boolean = route is GeminiRoute.ViaBackend

    private val http by lazy {
        OkHttpClient.Builder().connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS).readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS).build()
    }

    // CONSTRAINT: InstallBearer registers from inside a backend call that holds one of the shared dispatcher's per-host slots, so registration gets its own dispatcher, or calls waiting on it could take every slot and deadlock.
    private val registering by lazy { http.newBuilder().dispatcher(Dispatcher()).build() }

    @Volatile
    private var install: InstallToken? = null

    @Volatile
    private var direct: DirectVoice? = null

    fun installToken(context: Context): InstallToken = install ?: synchronized(this) {
        install ?: InstallToken(
            PrefsTokenStore(context.applicationContext.getSharedPreferences(INSTALL_PREFS, Context.MODE_PRIVATE), KeystoreCipher()),
            if (route is GeminiRoute.ViaBackend) BackendRegistration(OkHttpCalls(registering), route.backend) else Registration { throw noBackend() },
        ).also { install = it }
    }

    fun installRemoval(): InstallRemoval =
        if (route is GeminiRoute.ViaBackend) BackendInstallRemoval(OkHttpCalls(http), route.backend) else InstallRemoval { throw noBackend() }

    fun transcriptUploads(context: Context): TranscriptUploads =
        if (route is GeminiRoute.ViaBackend) {
            BackendTranscriptUploads(OkHttpCalls(http), installToken(context), route.backend, BuildConfig.VERSION_NAME, Platform.Android)
        } else {
            NoTranscriptServer
        }

    fun vehicleKnowledge(context: Context): VehicleKnowledge =
        if (route is GeminiRoute.ViaBackend) {
            BackendVehicleKnowledge(OkHttpCalls(backendClient(context)), route.backend)
        } else {
            NoBackendKnowledge
        }

    fun speechPreconnect(context: Context, log: VoiceLog): SpeechPreconnect = when (route) {
        null -> SpeechPreconnect { Preconnect.Skipped(DEMO_VOICE) }
        is GeminiRoute.Direct -> GeminiPreconnect(OkHttpGeminiStream(http, route, log)) { true }
        is GeminiRoute.ViaBackend -> {
            val token = installToken(context)
            val relay = GeminiPreconnect(OkHttpGeminiStream(backendClient(context), route, log)) { token.stored() != null }
            SpeechPreconnect { directStack()?.let { directVoice(context, route).preconnect(it, log).preconnect() } ?: relay.preconnect() }
        }
    }

    private fun directVoice(context: Context, backend: GeminiRoute.ViaBackend): DirectVoice = direct ?: synchronized(this) {
        direct ?: DirectVoice(OkHttpCalls(backendClient(context)), backend.backend, http).also { direct = it }
    }

    private fun backendClient(context: Context): OkHttpClient = http.newBuilder().addInterceptor(InstallBearer(installToken(context))).build()

    private fun noBackend() = BackendRefused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")

    fun vendors(context: Context, log: VoiceLog, turnModels: TurnModels<OrtSession>): VoiceVendors {
        log.write("turn models vad=${TurnModels.SILERO} turn_end=${TurnModels.SMART_TURN}")
        val gemini = when (route) {
            null -> {
                log.write("DEMO VOICE: this build has no OTTO_BACKEND_URL and no GEMINI_API_KEY, so Otto hears and speaks through the demo vendors")
                return voices(DemoSpeechToText(), DemoLanguageModel(), SilentTextToSpeech(), NoConsultant, NoFeedbackBox, turnModels)
            }
            is GeminiRoute.Direct -> {
                log.write("DIRECT GEMINI KEY: this debug build has no OTTO_BACKEND_URL, so it calls Gemini with the key built into the APK")
                http
            }
            is GeminiRoute.ViaBackend -> {
                log.write("voice route=backend url=${route.backend}")
                backendClient(context)
            }
        }
        val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val consultant = if (route is GeminiRoute.ViaBackend) BackendConsultant(OkHttpCalls(gemini), route.backend) else NoConsultant
        val feedback = if (route is GeminiRoute.ViaBackend) BackendFeedbackBox(OkHttpCalls(gemini), route.backend, BuildConfig.VERSION_NAME, Platform.Android) else NoFeedbackBox
        val stack = directStack()
        if (route is GeminiRoute.ViaBackend && stack != null) {
            log.write(DirectVoice.vendors(stack))
            val direct = directVoice(context, route)
            val speechToText = direct.speechToText(stack, log, background)
            val textToSpeech = direct.textToSpeech(stack, log, background)
            return voices(speechToText, direct.model(stack, log), textToSpeech, consultant, feedback, turnModels, direct.talkLedger(log, background), stack.clips)
        }
        log.write("voice vendors stt=${LiveTranscribeWire.MODEL} model=${GeminiTextRequest.MODEL} tts=${GeminiSpeechWire.MODEL}")
        val stream = OkHttpGeminiStream(gemini, route, log)
        val sockets = OkHttpLiveSockets(gemini.newBuilder().readTimeout(0, TimeUnit.SECONDS).pingInterval(LiveTranscribeWire.PING_EVERY.inWholeSeconds, TimeUnit.SECONDS).build(), log).along(route)
        val speechToText = GeminiSpeechToText(sockets, background, TimeSource.Monotonic, log)
        return voices(speechToText, GeminiLanguageModel(stream), GeminiTextToSpeech(stream, background, log), consultant, feedback, turnModels)
    }

    private fun voices(
        speechToText: SpeechToText,
        model: LanguageModel,
        textToSpeech: TextToSpeech,
        consultant: Consultant,
        feedback: FeedbackBox,
        turnModels: TurnModels<OrtSession>,
        talkLedger: TalkLedger? = null,
        clips: ClipSet = ClipSet.Gemini,
    ) = VoiceVendors(
        speechToText = speechToText,
        model = model,
        textToSpeech = textToSpeech,
        voiceActivity = SileroVoiceActivity(turnModels.silero),
        turnEndModel = SmartTurnEnd(turnModels.smartTurn),
        consultant = consultant,
        feedback = feedback,
        talkLedger = talkLedger,
        clips = clips,
    )

    fun fixedClips(context: Context, set: ClipSet, log: VoiceLog): FixedClips =
        FixedClips.load({ name -> context.assets.open(set.path(name)).use { it.readBytes() } }, log)

    fun callDistiller(context: Context, log: VoiceLog): CallDistiller = when (route) {
        null -> CallDistiller { _, _ -> Distilled.Retry(NO_ROUTE) }
        is GeminiRoute.Direct -> GeminiCallDistiller(OkHttpGeminiStream(http, route, log), log)
        is GeminiRoute.ViaBackend -> GeminiCallDistiller(OkHttpGeminiStream(backendClient(context), route, log), log)
    }
}
