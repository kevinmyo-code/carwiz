package app.otto

import android.app.Application
import app.otto.backend.AccountLink
import app.otto.backend.GoogleIdentityTokens
import app.otto.backend.OkHttpCalls
import app.otto.backend.PrefsAccountStore
import app.otto.backend.ShownActivity
import app.otto.backend.WantedBuildsSource
import app.otto.background.BackgroundControls
import app.otto.background.BackgroundHost
import app.otto.background.LinkGate
import app.otto.background.backgroundWork
import app.otto.background.createDriveAlertChannel
import app.otto.background.createRecallChannel
import app.otto.background.keepServiceStarted
import app.otto.background.postDriveAlert
import app.otto.background.startOttoService
import app.otto.ble.BleRadio
import app.otto.ble.DongleCompanion
import app.otto.ble.dongleCompanion
import app.otto.ble.keepOnlyTheHeldDongle
import app.otto.car.VpicVinDecoder
import app.otto.cartesia.SonicSpeaker
import app.otto.cartools.GarageNameBook
import app.otto.crash.CrashCollection
import app.otto.crash.FirebaseCrashCollection
import app.otto.garage.AdapterRadio
import app.otto.garage.CarHandovers
import app.otto.garage.CarLeftover
import app.otto.garage.PendingLog
import app.otto.garage.SealedReports
import app.otto.garage.VinDecoder
import app.otto.garage.model3d.Car3dFolder
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.CarBuilds
import app.otto.garage.walk.CarWalkFolder
import app.otto.garage.walk.CarWalking
import app.otto.graph.AppUpdates
import app.otto.graph.BackendPorts
import app.otto.graph.DataDeletion
import app.otto.graph.GraphScopes
import app.otto.graph.MemoryFiles
import app.otto.graph.OttoGraph
import app.otto.graph.PhoneFiles
import app.otto.graph.PhoneSync
import app.otto.graph.SyncPorts
import app.otto.graph.UpdatePorts
import app.otto.graph.UserSwitches
import app.otto.log.AndroidDebugLog
import app.otto.log.RollingLogFile
import app.otto.log.catchCrashes
import app.otto.log.sharedDebugLog
import app.otto.log.writePastExits
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.photo.cameraShot
import app.otto.privacy.androidFiles
import app.otto.privacy.deleteFolder
import app.otto.push.fetchPushToken
import app.otto.settings.SavedAiConsent
import app.otto.settings.SavedAppearance
import app.otto.settings.SavedCarAlerts
import app.otto.settings.SavedDeclinedBuild
import app.otto.settings.SavedHelpImprove
import app.otto.settings.SavedRecallAlerts
import app.otto.settings.SavedRemembers
import app.otto.settings.SavedVoice
import app.otto.settings.VoiceSettings
import app.otto.settings.phoneRegions
import app.otto.settings.unitsFor
import app.otto.setup.AndroidPhoneSetup
import app.otto.storage.CarPhotoFolder
import app.otto.storage.DriveFolder
import app.otto.storage.FileText
import app.otto.storage.MemoryFolder
import app.otto.storage.PastCallsFolder
import app.otto.storage.SetAsideFolder
import app.otto.storage.car3dFolder
import app.otto.storage.carBuildFolder
import app.otto.storage.carWalkFolder
import app.otto.sync.AesGcmCipher
import app.otto.sync.SyncServer
import app.otto.ui.OwnCarCheckPages
import app.otto.ui.sharedPdfs
import app.otto.update.PlayStore
import app.otto.voice.ClipDecoder
import app.otto.voice.ClipsAhead
import app.otto.voice.FixedClips
import app.otto.voice.HomeWarmUp
import app.otto.voice.MediaCodecClipDecoder
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VendorWiring
import app.otto.voice.VoiceSetting
import app.otto.voice.onnx.OrtTurnModels
import app.otto.voice.phoneCall
import app.otto.voice.turn.TurnModels
import app.otto.voice.voiceLog
import app.otto.walk.CameraXWalkCamera
import app.otto.walk.SensorWalkMotion
import app.otto.walk.WalkGear
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.firebase.FirebaseApp
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

open class OttoApplication : Application(), BackgroundHost {
    private val scope = MainScope()

    private val locale: Locale get() = Locale.getDefault(Locale.Category.FORMAT)

    val units: Units get() = unitsFor(locale)

    val savedAppearance: SavedAppearance by lazy { SavedAppearance(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedHelpImprove: SavedHelpImprove by lazy { SavedHelpImprove(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedRecallAlerts: SavedRecallAlerts by lazy { SavedRecallAlerts(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedCarAlerts: SavedCarAlerts by lazy { SavedCarAlerts(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedRemembers: SavedRemembers by lazy { SavedRemembers(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedAiConsent: SavedAiConsent by lazy { SavedAiConsent(getSharedPreferences("settings", MODE_PRIVATE)) }

    val voiceSetting: VoiceSetting by lazy {
        VoiceSetting(SavedVoice(getSharedPreferences("settings", MODE_PRIVATE)), phoneRegions(this, locale), SonicSpeaker.ready)
    }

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
        ClipsAhead(CoroutineScope(scope.coroutineContext + clipWork), log, voiceSetting.voice, Random.Default) { voice -> FixedClips.load(voice, ::clipBytes, clipDecoder, log) }
    }

    private fun clipBytes(name: String): ByteArray = assets.open("${FixedClips.FOLDER}/$name").use { it.readBytes() }

    private val turnModels: TurnModels by lazy { TurnModels(OrtTurnModels(::turnModelBytes), scope) }

    protected open fun turnModelBytes(path: String): ByteArray = assets.open(path).use { it.readBytes() }

    private val garageCopies: SetAsideFolder by lazy { SetAsideFolder(filesDir, "garage-unreadable", Clock.System::now) }

    val carPhotos: CarPhotoFolder by lazy { CarPhotoFolder(filesDir) }

    val car3d: Car3dFolder by lazy { car3dFolder(filesDir) }

    val carWalks: CarWalkFolder by lazy { carWalkFolder(filesDir) }

    val carBuilds: CarBuilds by lazy {
        CarBuilds(vendorWiring.carBuilds(this, debugLog), vendorWiring.builderDesk(debugLog), carBuildFolder(filesDir, carWalks, car3d), scope)
    }

    val car3dShelf: Car3dShelf by lazy { Car3dShelf(car3d, carBuilds, scope) }

    val carWalking: CarWalking by lazy { CarWalking(carWalks, scope, carBuilds::forget, carBuilds::photographed) }

    open val walkGear: WalkGear by lazy { WalkGear(CameraXWalkCamera(this), SensorWalkMotion(this)) }

    private val linkGate = LinkGate()

    protected open val radio: AdapterRadio get() = BleRadio(this, debugLog)

    protected open val vinDecoder: VinDecoder get() = VpicVinDecoder(OkHttpCalls(OkHttpClient()))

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
            radio,
            AndroidPhoneSetup(this) { appUpdates.waiting },
            BuildConfig.VERSION_NAME,
            vinDecoder,
            BackendPorts(
                vendorWiring.uploadsTranscripts,
                vendorWiring.transcriptUploads(this),
                vendorWiring.outcomeUploads(this),
                vendorWiring.logUploads(this),
                vendorWiring.feedback(this),
                vendorWiring.pushRegistrations(this),
                vehicleKnowledge,
            ),
            UserSwitches(
                savedRemembers.on,
                savedHelpImprove.on,
                savedRecallAlerts.on,
                savedCarAlerts.on,
                voiceSetting,
                VoiceSettings(savedAppearance, savedRecallAlerts, savedCarAlerts, savedHelpImprove, savedRemembers, voiceSetting)::choose,
            ),
            linkGate.open,
            linkGate.appShown,
            ::units,
            { mode, car, parts -> phoneCall(this, vendorWiring, parts, clips.decoded(), turnModels, debugLog, mode, car, voiceSetting.voice::value) },
            cameraShot(this)::delete,
            mapOf(
                CarLeftover.Photo to { carPhotos.remove(it) },
                CarLeftover.Model3d to { car3dShelf.remove(it) },
                CarLeftover.Walk to { car -> carBuilds.forget(car).also { carWalks.remove(car) } },
                CarLeftover.Reports to { deleteFolder(sharedPdfs(this)) },
            ),
            debugLog,
            pendingLog,
            log,
        )
    }

    protected open val vehicleKnowledge: VehicleKnowledge get() = vendorWiring.vehicleKnowledge(this)

    val carCheckPages: OwnCarCheckPages by lazy { OwnCarCheckPages(graph.carChecks) }

    val sealedReports: SealedReports by lazy {
        SealedReports(vendorWiring.reportSealer(this), { MessageDigest.getInstance("SHA-256").digest(it) }, debugLog)
    }

    val carHandovers: CarHandovers by lazy {
        CarHandovers(graph.garage, vendorWiring.carTransfers(this, debugLog), AesGcmCipher(), Clock.System, debugLog)
    }

    protected open val wantedBuilds: WantedBuildsSource get() = vendorWiring.wantedBuilds()

    protected open val playUpdates: AppUpdateManager get() = AppUpdateManagerFactory.create(this)

    val playStore: PlayStore by lazy { PlayStore(playUpdates) }

    val appUpdates: AppUpdates by lazy {
        graph.appUpdates(BuildConfig.VERSION_CODE, UpdatePorts(wantedBuilds, { playStore.canUpdate(it) }, SavedDeclinedBuild(getSharedPreferences("settings", MODE_PRIVATE))))
    }

    val homeWarmUp: HomeWarmUp by lazy {
        val speech = vendorWiring.speechPreconnect(this) { savedAiConsent.agreed.value }
        HomeWarmUp(speech, CoroutineScope(scope.coroutineContext + Dispatchers.IO), TimeSource.Monotonic, voiceLog(debugLog))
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

    protected open val syncServer: SyncServer get() = vendorWiring.syncServer(this)

    val phoneSync: PhoneSync by lazy { graph.phoneSync(BuildConfig.VERSION_CODE, account, SyncPorts(syncServer, AesGcmCipher())) }

    val dataDeletion: DataDeletion by lazy {
        val own = androidFiles(filesDir, garageCopies, sharedDebugLog(this), sharedPdfs(this), cameraShot(this).file, carPhotos, car3dShelf, carWalks, carBuilds, dongleCompanion, debugLog)
        graph.dataDeletion(vendorWiring.installToken(this), vendorWiring.installRemoval(), phoneSync, own, Dispatchers.IO)
    }

    override val background: BackgroundControls by lazy {
        BackgroundControls(
            workOnceKnown = backgroundWork(graph.currentCall.call, graph.carWatch.stateOnceRestored, graph.garage.garage).stateIn(scope, SharingStarted.Eagerly, null),
            keepsPhoneAwake = graph.carWatch.keepsPhoneAwake,
            hangUp = graph.currentCall::end,
            disconnect = graph.carWatch::disconnect,
            adapterNearby = graph.carWatch::adapterNearby,
            log = debugLog,
            gate = linkGate,
        )
    }

    protected open fun keepCrashes() = catchCrashes(graph.logUploader::crashed)

    override fun onCreate() {
        super.onCreate()
        crashCollection()?.let { crashes -> scope.launch { savedHelpImprove.on.collect(crashes::collect) } }
        keepCrashes()
        graph.start()
        scope.launch(memoryWork) { debugLog.writePastExits(this@OttoApplication) }
        createDriveAlertChannel()
        createRecallChannel()
        fetchPushToken(graph.pushToken)
        scope.launch { graph.driveAlerts { alert, make, silent -> postDriveAlert(alert, make, units, debugLog, silent) }.run() }
        scope.launch { dongleCompanion.keepOnlyTheHeldDongle(graph.carWatch.stateOnceRestored) }
        clips.decodeAhead()
        scope.launch { appUpdates.run() }
        scope.launch(memoryWork) { phoneSync.run() }
        scope.launch {
            keepServiceStarted(background.workOnceKnown.filterNotNull(), linkGate.appShown, start = { work -> startOttoService(work, background) }, stopped = background.refusal::clear)
        }
    }
}
