package app.otto

import android.app.Application
import app.otto.backend.WantedBuildsSource
import app.otto.background.BackgroundControls
import app.otto.background.BackgroundHost
import app.otto.background.BackgroundWork
import app.otto.background.LinkGate
import app.otto.background.backgroundWork
import app.otto.background.createDriveAlertChannel
import app.otto.background.createRecallChannel
import app.otto.background.keepServiceStarted
import app.otto.background.postDriveAlert
import app.otto.background.startOttoService
import app.otto.backend.AccountLink
import app.otto.backend.GoogleIdentityTokens
import app.otto.backend.PrefsAccountStore
import app.otto.backend.ShownActivity
import app.otto.ble.BleRadio
import app.otto.ble.DongleCompanion
import app.otto.ble.dongleCompanion
import app.otto.car.VpicVinDecoder
import app.otto.cartools.GarageNameBook
import app.otto.cartools.toCarAlert
import app.otto.crash.CrashCollection
import app.otto.crash.FirebaseCrashCollection
import app.otto.garage.DriveAlert
import app.otto.garage.PendingLog
import app.otto.graph.AppUpdates
import app.otto.graph.BackendPorts
import app.otto.graph.GraphScopes
import app.otto.graph.MemoryFiles
import app.otto.graph.OttoGraph
import app.otto.graph.PhoneFiles
import app.otto.graph.UpdatePorts
import app.otto.graph.UserSwitches
import app.otto.log.AndroidDebugLog
import app.otto.log.RollingLogFile
import app.otto.log.catchCrashes
import app.otto.log.sharedDebugLog
import app.otto.model.Units
import app.otto.obd.LogTopic
import app.otto.photo.cameraShot
import app.otto.privacy.DataDeletion
import app.otto.privacy.SavedPhoneData
import app.otto.settings.SavedAiConsent
import app.otto.settings.SavedAppearance
import app.otto.settings.SavedDeclinedBuild
import app.otto.settings.SavedHelpImprove
import app.otto.settings.SavedRecallAlerts
import app.otto.settings.SavedRemembers
import app.otto.settings.unitsFor
import app.otto.storage.CarPhotoFolder
import app.otto.storage.DriveFolder
import app.otto.storage.FileText
import app.otto.storage.MemoryFolder
import app.otto.storage.PastCallsFolder
import app.otto.storage.SetAsideFolder
import app.otto.ui.sharedLogbooks
import app.otto.update.PlayStore
import app.otto.voice.AlertInCall
import app.otto.voice.AlertUnsaid
import app.otto.voice.CallClips
import app.otto.voice.ClipDecoder
import app.otto.voice.ClipsAhead
import app.otto.voice.DriveAlertNotice
import app.otto.voice.FixedClips
import app.otto.voice.HomeWarmUp
import app.otto.voice.MediaCodecClipDecoder
import app.otto.voice.RaisedAlert
import app.otto.voice.VendorWiring
import app.otto.voice.onnx.OrtTurnModels
import app.otto.voice.phoneCall
import app.otto.voice.turn.TurnModels
import app.otto.voice.voiceLog
import app.otto.push.fetchPushToken
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.firebase.FirebaseApp
import java.io.File
import java.util.Locale
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

open class OttoApplication : Application(), BackgroundHost {
    private val scope = MainScope()

    val units: Units get() = unitsFor(Locale.getDefault(Locale.Category.FORMAT))

    val savedAppearance: SavedAppearance by lazy { SavedAppearance(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedHelpImprove: SavedHelpImprove by lazy { SavedHelpImprove(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedRecallAlerts: SavedRecallAlerts by lazy { SavedRecallAlerts(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedRemembers: SavedRemembers by lazy { SavedRemembers(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedAiConsent: SavedAiConsent by lazy { SavedAiConsent(getSharedPreferences("settings", MODE_PRIVATE)) }

    protected open fun crashCollection(): CrashCollection? = FirebaseCrashCollection.takeIf { FirebaseApp.getApps(this).isNotEmpty() }

    private val pendingLog = PendingLog()

    val debugLog: AndroidDebugLog by lazy { AndroidDebugLog(RollingLogFile(File(filesDir, "logs")), uploads = pendingLog) }

    val dongleCompanion: DongleCompanion by lazy { dongleCompanion(this, debugLog) }

    protected open val backendUrl: String? get() = BuildConfig.OTTO_BACKEND_URL.ifBlank { null }

    val vendorWiring: VendorWiring by lazy { VendorWiring(backendUrl, voiceLog(debugLog)) }

    protected open val clipDecoder: ClipDecoder get() = MediaCodecClipDecoder(::clipBytes)

    protected open val clipWork: CoroutineDispatcher get() = Dispatchers.Default

    val clips: ClipsAhead by lazy {
        val log = voiceLog(debugLog)
        ClipsAhead(CoroutineScope(scope.coroutineContext + clipWork), log) { CallClips.of(FixedClips.load({ clipBytes(it) }, clipDecoder, log), Random.Default) }
    }

    private fun clipBytes(name: String): ByteArray = assets.open("${FixedClips.FOLDER}/$name").use { it.readBytes() }

    private val turnModels: TurnModels by lazy { TurnModels(OrtTurnModels(::turnModelBytes), scope) }

    protected open fun turnModelBytes(path: String): ByteArray = assets.open(path).use { it.readBytes() }

    private val garageCopies: SetAsideFolder by lazy { SetAsideFolder(filesDir, "garage-unreadable", Clock.System::now) }

    val carPhotos: CarPhotoFolder by lazy { CarPhotoFolder(filesDir) }

    private val linkGate = LinkGate()

    protected open val pastCallsWork: CoroutineDispatcher get() = Dispatchers.IO

    protected open val memoryWork: CoroutineDispatcher get() = Dispatchers.IO

    protected open val reachesBackend: Boolean get() = backendUrl != null

    val graph: OttoGraph by lazy {
        val log = voiceLog(debugLog)
        val pastCalls = PastCallsFolder(filesDir, pastCallsWork)
        val memory = if (reachesBackend) MemoryFolder(filesDir, memoryWork).let { MemoryFiles(it.memory, it.unreadable, vendorWiring.callDistiller(this, log)) } else null
        OttoGraph(
            GraphScopes(screen = scope, calls = scope, work = CoroutineScope(scope.coroutineContext + memoryWork)),
            PhoneFiles(FileText(File(filesDir, "garage.json")), garageCopies, FileText(File(filesDir, "held-adapter.json")), DriveFolder(filesDir), pastCalls.calls, pastCalls.unreadable, memory, FileText(File(filesDir, "logs/crash.json"))),
            BleRadio(this, debugLog),
            VpicVinDecoder(OkHttpClient()),
            BackendPorts(vendorWiring.uploadsTranscripts, vendorWiring.transcriptUploads(this), vendorWiring.outcomeUploads(this), vendorWiring.logUploads(this), vendorWiring.feedback(this), vendorWiring.pushRegistrations(this)),
            UserSwitches(savedRemembers.on, savedHelpImprove.on, savedRecallAlerts.on),
            linkGate.open,
            linkGate.appShown,
            ::units,
            { mode, car, parts -> phoneCall(this, vendorWiring, parts, clips.decoded(), turnModels, debugLog, mode, car) },
            cameraShot(this)::delete,
            debugLog,
            pendingLog,
            log,
        )
    }

    protected open val wantedBuilds: WantedBuildsSource get() = vendorWiring.wantedBuilds()

    protected open val playUpdates: AppUpdateManager get() = AppUpdateManagerFactory.create(this)

    val playStore: PlayStore by lazy { PlayStore(playUpdates) }

    val appUpdates: AppUpdates by lazy {
        graph.appUpdates(BuildConfig.VERSION_CODE, UpdatePorts(wantedBuilds, { playStore.canUpdate(it) }, SavedDeclinedBuild(getSharedPreferences("settings", MODE_PRIVATE))))
    }

    val homeWarmUp: HomeWarmUp by lazy {
        val log = voiceLog(debugLog)
        HomeWarmUp(vendorWiring.speechPreconnect(this, log), CoroutineScope(scope.coroutineContext + Dispatchers.IO), TimeSource.Monotonic, log)
    }

    val shownActivity = ShownActivity()

    val account: AccountLink by lazy {
        val log = voiceLog(debugLog)
        AccountLink(
            vendorWiring.accountServer(this),
            GoogleIdentityTokens(BuildConfig.OTTO_GOOGLE_WEB_CLIENT_ID, shownActivity::current, log),
            PrefsAccountStore(getSharedPreferences(PrefsAccountStore.PREFS, MODE_PRIVATE)),
            GarageNameBook(graph.garage),
            vendorWiring.installToken(this),
            log,
        )
    }

    val dataDeletion: DataDeletion by lazy {
        DataDeletion(
            vendorWiring.installToken(this),
            vendorWiring.installRemoval(),
            SavedPhoneData(graph.carWatch::letGo, graph.garage, graph.heldAdapter, garageCopies, graph.callHistory, graph.callMemory, debugLog, sharedDebugLog(this), sharedLogbooks(this), cameraShot(this).file, carPhotos, graph.drives, account::forgetOnPhone),
            callRunning = { graph.currentCall.onACall },
            log = debugLog,
            uploadsHeld = { work -> graph.transcriptUploader.held { graph.outcomeUploader.held { graph.logUploader.droppingUnsent(work) } } },
            withholdUnsent = {
                val calls = graph.callHistory.withholdDue()
                val outcomes = graph.outcomeUploader.withholdUnsent()
                calls && outcomes
            },
        )
    }

    override val background: BackgroundControls by lazy {
        BackgroundControls(
            work = backgroundWork(graph.currentCall.call, graph.carWatch.state, graph.garage.garage).stateIn(scope, SharingStarted.Eagerly, BackgroundWork.None),
            hangUp = graph.currentCall::end,
            disconnect = graph.carWatch::disconnect,
            adapterNearby = graph.carWatch::adapterNearby,
            log = debugLog,
            gate = linkGate,
        )
    }

    private fun routeDriveAlert(alert: DriveAlert) {
        val make = ownCarMake()
        val inCall = graph.currentCall.alerted(RaisedAlert(alert.toCarAlert(units, make), DriveAlertNotice(alert, ::postUnsaidAlert)))
        postDriveAlert(alert, make, units, debugLog, silent = inCall == AlertInCall.Spoken)
    }

    private fun ownCarMake(): String? = graph.garage.garage.value?.let { saved -> saved.ownCar?.let(saved::car) }?.details?.make

    private fun postUnsaidAlert(alert: DriveAlert, why: AlertUnsaid) {
        debugLog.write(LogTopic.Live, "Otto did not speak the alert (${why.name}), so it shows again with sound")
        postDriveAlert(alert, ownCarMake(), units, debugLog)
    }

    protected open fun keepCrashes() = catchCrashes(graph.logUploader::crashed)

    override fun onCreate() {
        super.onCreate()
        crashCollection()?.let { crashes -> scope.launch { savedHelpImprove.on.collect(crashes::collect) } }
        keepCrashes()
        graph.start()
        createDriveAlertChannel()
        createRecallChannel()
        fetchPushToken(graph.pushToken)
        scope.launch { graph.carWatch.alerts.collect(::routeDriveAlert) }
        clips.decodeAhead()
        scope.launch { appUpdates.run() }
        scope.launch {
            keepServiceStarted(background.work, linkGate.appShown, start = { work -> startOttoService(work, background) }, stopped = background.refusal::clear)
        }
    }
}
