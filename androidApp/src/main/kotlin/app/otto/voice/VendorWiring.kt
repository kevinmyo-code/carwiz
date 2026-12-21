package app.otto.voice

import android.content.Context
import app.otto.BuildConfig
import app.otto.backend.BackendConsultant
import app.otto.backend.BackendFeedbackBox
import app.otto.backend.BackendInstallRemoval
import app.otto.backend.BackendOutcomeUploads
import app.otto.backend.BackendRefused
import app.otto.backend.BackendRegistration
import app.otto.backend.BackendTranscriptUploads
import app.otto.backend.BackendVehicleKnowledge
import app.otto.backend.InstallBearer
import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.backend.KeystoreCipher
import app.otto.backend.NoBackendKnowledge
import app.otto.backend.NoOutcomeServer
import app.otto.backend.NoTranscriptServer
import app.otto.backend.OkHttpCalls
import app.otto.backend.Platform
import app.otto.backend.PrefsTokenStore
import app.otto.backend.Registration
import app.otto.garage.OutcomeUploads
import app.otto.voice.demo.DemoLanguageModel
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import app.otto.voice.demo.SilentTextToSpeech
import app.otto.voice.turn.SileroVoiceActivity
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.Dispatcher
import okhttp3.OkHttpClient

class VendorWiring(private val backend: String?) {
    private companion object {
        const val CONNECT_TIMEOUT_S = 10L
        const val READ_TIMEOUT_S = 30L
        const val INSTALL_PREFS = "install"
        const val DEMO_VOICE = "demo_voice"
        const val NO_BEDROCK_KEY = "this build has no OTTO_BACKEND_URL, so it has no Bedrock key to distil with"
    }

    val demoVoice: Boolean = backend == null

    val uploadsTranscripts: Boolean = backend != null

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
            if (backend != null) BackendRegistration(OkHttpCalls(registering), backend) else Registration { throw noBackend() },
        ).also { install = it }
    }

    fun installRemoval(): InstallRemoval =
        if (backend != null) BackendInstallRemoval(OkHttpCalls(http), backend) else InstallRemoval { throw noBackend() }

    fun transcriptUploads(context: Context): TranscriptUploads =
        if (backend != null) {
            BackendTranscriptUploads(OkHttpCalls(http), installToken(context), backend, BuildConfig.VERSION_NAME, Platform.Android)
        } else {
            NoTranscriptServer
        }

    fun outcomeUploads(context: Context): OutcomeUploads =
        if (backend != null) {
            BackendOutcomeUploads(OkHttpCalls(http), installToken(context), backend, BuildConfig.VERSION_NAME, Platform.Android)
        } else {
            NoOutcomeServer
        }

    fun vehicleKnowledge(context: Context): VehicleKnowledge =
        if (backend != null) {
            BackendVehicleKnowledge(OkHttpCalls(backendClient(context)), backend)
        } else {
            NoBackendKnowledge
        }

    fun speechPreconnect(context: Context, log: VoiceLog): SpeechPreconnect =
        if (backend == null) SpeechPreconnect { Preconnect.Skipped(DEMO_VOICE) } else directVoice(context, backend).preconnect(log)

    private fun directVoice(context: Context, backend: String): DirectVoice = direct ?: synchronized(this) {
        direct ?: DirectVoice(OkHttpCalls(backendClient(context)), backend, http).also { direct = it }
    }

    private fun backendClient(context: Context): OkHttpClient = http.newBuilder().addInterceptor(InstallBearer(installToken(context))).build()

    private fun noBackend() = BackendRefused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")

    fun vendors(context: Context, log: VoiceLog, turnModels: TurnModels): VoiceVendors {
        log.write("turn models vad=${TurnModels.SILERO} turn_end=${TurnModels.SMART_TURN}")
        if (backend == null) {
            log.write("DEMO VOICE: this build has no OTTO_BACKEND_URL, so Otto hears and speaks through the demo vendors")
            return voices(DemoSpeechToText(), DemoLanguageModel(), SilentTextToSpeech(), NoConsultant, NoFeedbackBox, turnModels)
        }
        log.write("voice route=backend url=$backend")
        log.write(DirectVoice.VENDORS)
        val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val calls = OkHttpCalls(backendClient(context))
        val direct = directVoice(context, backend)
        return voices(
            direct.speechToText(log, background),
            direct.model(log),
            direct.textToSpeech(log),
            BackendConsultant(calls, backend),
            BackendFeedbackBox(calls, backend, BuildConfig.VERSION_NAME, Platform.Android),
            turnModels,
            direct.talkLedger(log, background),
            direct.alertCap,
        )
    }

    private fun voices(
        speechToText: SpeechToText,
        model: LanguageModel,
        textToSpeech: TextToSpeech,
        consultant: Consultant,
        feedback: FeedbackBox,
        turnModels: TurnModels,
        talkLedger: TalkLedger? = null,
        alertCap: AlertCap? = null,
    ) = VoiceVendors(
        speechToText = speechToText,
        model = model,
        textToSpeech = textToSpeech,
        voiceActivity = SileroVoiceActivity(turnModels.silero),
        turnEndModel = SmartTurnEnd(turnModels.smartTurn),
        consultant = consultant,
        feedback = feedback,
        talkLedger = talkLedger,
        alertCap = alertCap,
    )

    fun fixedClips(context: Context, log: VoiceLog): FixedClips =
        FixedClips.load({ name -> context.assets.open("${FixedClips.FOLDER}/$name").use { it.readBytes() } }, log)

    fun callDistiller(context: Context, log: VoiceLog): CallDistiller =
        if (backend == null) CallDistiller { _, _, _ -> Distilled.Retry(NO_BEDROCK_KEY) } else directVoice(context, backend).distiller(log)
}
