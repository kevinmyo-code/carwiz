package app.otto.voice

import android.content.Context
import app.otto.BuildConfig
import app.otto.backend.AccountServer
import app.otto.backend.BackendAccountServer
import app.otto.backend.BackendCarBuilds
import app.otto.backend.BackendCarTransfers
import app.otto.backend.BackendInstallRemoval
import app.otto.backend.BackendLogUploads
import app.otto.backend.BackendOutcomeUploads
import app.otto.backend.BackendPushRegistrations
import app.otto.backend.BackendRefused
import app.otto.backend.BackendRegistration
import app.otto.backend.BackendReportSealer
import app.otto.backend.BackendSyncServer
import app.otto.backend.BackendTranscriptUploads
import app.otto.backend.BackendVehicleKnowledge
import app.otto.backend.BackendWantedBuilds
import app.otto.backend.BearerCalls
import app.otto.backend.BuilderDesk
import app.otto.backend.Http
import app.otto.backend.InstallBearer
import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.backend.KeystoreCipher
import app.otto.backend.NoBackendKnowledge
import app.otto.backend.NoCarBuilds
import app.otto.backend.NoCarTransferServer
import app.otto.backend.NoLogServer
import app.otto.backend.NoOutcomeServer
import app.otto.backend.NoPushServer
import app.otto.backend.NoReportSealer
import app.otto.backend.NoTranscriptServer
import app.otto.backend.NoWantedBuilds
import app.otto.backend.OkHttpCalls
import app.otto.backend.OkHttpFileTransfers
import app.otto.backend.Platform
import app.otto.backend.PlayIntegrityProver
import app.otto.backend.PrefsTokenStore
import app.otto.backend.PushRegistrations
import app.otto.backend.Registration
import app.otto.backend.TestLabCheck
import app.otto.backend.WantedBuildsSource
import app.otto.bedrock.OkHttpConverseStream
import app.otto.cartesia.OkHttpCartesiaSockets
import app.otto.garage.CarTransferServer
import app.otto.garage.LogUploads
import app.otto.garage.OutcomeUploads
import app.otto.garage.ReportSealer
import app.otto.garage.model3d.CarBuildDesk
import app.otto.garage.model3d.CarBuildServer
import app.otto.graph.AppBuild
import app.otto.graph.DirectVoice
import app.otto.graph.VendorLinks
import app.otto.obd.DebugLog
import app.otto.sync.SyncServer
import app.otto.voice.demo.DemoLanguageModel
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import app.otto.voice.demo.SilentTextToSpeech
import app.otto.voice.turn.SileroVoiceActivity
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import app.otto.voice.turn.TurnOneListener
import com.google.android.play.core.integrity.IntegrityManagerFactory
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.Dispatcher
import okhttp3.OkHttpClient

class VendorWiring(private val backend: String?, private val appLog: VoiceLog) {
    private companion object {
        const val CONNECT_TIMEOUT_S = 10L
        const val READ_TIMEOUT_S = 30L
        const val SOCKET_PING_EVERY_S = 20L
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

    private val sockets by lazy { http.newBuilder().readTimeout(0, TimeUnit.SECONDS).pingInterval(SOCKET_PING_EVERY_S, TimeUnit.SECONDS).build() }

    @Volatile
    private var install: InstallToken? = null

    @Volatile
    private var direct: DirectVoice? = null

    fun installToken(context: Context): InstallToken = install ?: synchronized(this) {
        install ?: InstallToken(
            PrefsTokenStore(context.applicationContext.getSharedPreferences(INSTALL_PREFS, Context.MODE_PRIVATE), KeystoreCipher()),
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
            if (backend != null) BackendRegistration(OkHttpCalls(registering), backend, TestLabCheck.deviceOf(context.contentResolver)) else Registration { throw noBackend() },
        ).also { install = it }
    }

    fun installRemoval(): InstallRemoval =
        if (backend != null) BackendInstallRemoval(OkHttpCalls(http), backend) else InstallRemoval { throw noBackend() }

    fun accountServer(context: Context): AccountServer =
        BackendAccountServer(if (backend != null) BearerCalls(OkHttpCalls(http), installToken(context)) else Http { throw noBackend() }, backend.orEmpty())

    fun syncServer(context: Context): SyncServer =
        BackendSyncServer(if (backend != null) OkHttpCalls(http) else Http { throw noBackend() }, installToken(context), backend.orEmpty())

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

    fun reportSealer(context: Context): ReportSealer =
        if (backend != null) BackendReportSealer(OkHttpCalls(backendClient(context)), backend) else NoReportSealer

    fun carTransfers(context: Context, log: DebugLog): CarTransferServer =
        if (backend != null) BackendCarTransfers(OkHttpCalls(backendClient(context)), backend, log) else NoCarTransferServer

    fun carBuilds(context: Context, log: DebugLog): CarBuildServer =
        if (backend != null) BackendCarBuilds(OkHttpCalls(backendClient(context)), backend, log) else NoCarBuilds

    fun builderDesk(log: DebugLog): CarBuildDesk = BuilderDesk(OkHttpCalls(http), OkHttpFileTransfers(http), log)

    fun wantedBuilds(): WantedBuildsSource =
        if (backend != null) BackendWantedBuilds(OkHttpCalls(http), backend, Platform.Android) else NoWantedBuilds

    fun logUploads(context: Context): LogUploads =
        if (backend != null) {
            BackendLogUploads(OkHttpCalls(http), installToken(context), backend, BuildConfig.VERSION_NAME, Platform.Android)
        } else {
            NoLogServer
        }

    fun pushRegistrations(context: Context): PushRegistrations =
        if (backend != null) {
            BackendPushRegistrations(OkHttpCalls(http), installToken(context), backend, BuildConfig.VERSION_NAME, Platform.Android)
        } else {
            NoPushServer
        }

    fun vehicleKnowledge(context: Context): VehicleKnowledge =
        if (backend != null) {
            BackendVehicleKnowledge(OkHttpCalls(backendClient(context)), backend)
        } else {
            NoBackendKnowledge
        }

    fun feedback(context: Context): FeedbackBox = if (backend != null) directVoice(context, backend).feedback else NoFeedbackBox

    fun speechPreconnect(context: Context, agreedToAi: () -> Boolean): SpeechPreconnect =
        if (backend == null) SpeechPreconnect { Preconnect.Skipped(DEMO_VOICE) } else directVoice(context, backend).preconnect(agreedToAi)

    private fun directVoice(context: Context, backend: String): DirectVoice = direct ?: synchronized(this) {
        direct ?: DirectVoice(
            OkHttpCalls(backendClient(context)),
            backend,
            VendorLinks(OkHttpConverseStream(http)) { what, log -> OkHttpCartesiaSockets(sockets, what, log) },
            AppBuild(BuildConfig.VERSION_NAME, Platform.Android),
            CoroutineScope(SupervisorJob() + Dispatchers.Default),
            PlayIntegrityProver { IntegrityManagerFactory.create(context.applicationContext) },
            appLog,
        ).also { direct = it }
    }

    private fun backendClient(context: Context): OkHttpClient = http.newBuilder().addInterceptor(InstallBearer(installToken(context))).build()

    private fun noBackend() = BackendRefused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")

    fun vendors(context: Context, log: VoiceLog, turnModels: TurnModels, voice: () -> OttoVoice): VoiceVendors {
        log.write("turn models vad=${TurnModels.SILERO} turn_end=${TurnModels.SMART_TURN} turn_over=${TurnModels.TURN_ONE}")
        if (backend == null) {
            log.write("DEMO VOICE: this build has no OTTO_BACKEND_URL, so Otto hears and speaks through the demo vendors")
            return VoiceVendors(DemoSpeechToText(), DemoLanguageModel(), SilentTextToSpeech(), SileroVoiceActivity(turnModels.silero), SmartTurnEnd(turnModels.smartTurn), NoConsultant, NoFeedbackBox, turnListener = TurnOneListener(turnModels.turnOne))
        }
        log.write("voice route=backend url=$backend")
        return directVoice(context, backend).vendors(turnModels, voice, log)
    }

    fun callDistiller(context: Context, log: VoiceLog): CallDistiller =
        if (backend == null) CallDistiller { _, _, _, _ -> Distilled.Retry(NO_BEDROCK_KEY) } else directVoice(context, backend).distiller(log)
}
