package app.otto

import android.app.Application
import app.otto.background.BackgroundControls
import app.otto.background.BackgroundHost
import app.otto.background.BackgroundWork
import app.otto.background.LinkGate
import app.otto.background.backgroundWork
import app.otto.background.createDriveAlertChannel
import app.otto.background.keepServiceStarted
import app.otto.background.postDriveAlert
import app.otto.background.startOttoService
import app.otto.ble.BleRadio
import app.otto.car.VpicVinDecoder
import app.otto.car.newCarId
import app.otto.cartools.BluetoothRequest
import app.otto.cartools.GarageAdapterSetup
import app.otto.cartools.GarageCarChoice
import app.otto.cartools.GarageCarTools
import app.otto.cartools.GarageDetailsBook
import app.otto.cartools.GarageDiagnosisBook
import app.otto.cartools.GarageDriveHistory
import app.otto.cartools.GarageGuestReads
import app.otto.cartools.GarageIntroBook
import app.otto.cartools.GarageNameBook
import app.otto.cartools.GarageMaintenanceBook
import app.otto.cartools.GaragePortLocations
import app.otto.cartools.adapterSeen
import app.otto.cartools.carSnapshot
import app.otto.cartools.toCarAlert
import app.otto.garage.CarWatch
import app.otto.garage.DriveBook
import app.otto.garage.DriveAlert
import app.otto.garage.GarageStore
import app.otto.garage.OutcomeUploader
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.garage.checkedPorts
import app.otto.garage.VinDecoding
import app.otto.obd.LogTopic
import app.otto.gemini.GeminiRoute
import app.otto.log.AndroidDebugLog
import app.otto.log.RollingLogFile
import app.otto.log.sharedDebugLog
import app.otto.model.Units
import app.otto.photo.cameraShot
import app.otto.privacy.DataDeletion
import app.otto.privacy.SavedPhoneData
import app.otto.settings.SavedAiConsent
import app.otto.settings.SavedAppearance
import app.otto.settings.SavedHelpImprove
import app.otto.settings.SavedRemembers
import app.otto.settings.unitsFor
import app.otto.storage.CarPhotoFolder
import app.otto.storage.DriveFolder
import app.otto.storage.FileText
import app.otto.storage.MemoryFolder
import app.otto.storage.PastCallsFolder
import app.otto.storage.SetAsideFolder
import app.otto.voice.CallHistory
import app.otto.voice.CallMemory
import app.otto.voice.CallSave
import app.otto.voice.DistillJob
import app.otto.voice.MemoryBook
import app.otto.voice.AlertInCall
import app.otto.voice.AlertUnsaid
import app.otto.voice.CarTools
import app.otto.voice.ClipSets
import app.otto.voice.CurrentCall
import app.otto.voice.DriveAlertNotice
import app.otto.voice.SetupRetry
import app.otto.voice.StoredCallMemory
import app.otto.voice.TranscriptUploader
import app.otto.voice.KnownCars
import app.otto.voice.RaisedAlert
import app.otto.voice.HomeWarmUp
import app.otto.voice.VendorWiring
import app.otto.voice.demo.NoCallMemory
import app.otto.voice.onnx.OrtTurnModels
import app.otto.voice.phoneCall
import app.otto.voice.turn.TurnModels
import app.otto.voice.voiceLog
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import okhttp3.OkHttpClient

open class OttoApplication : Application(), BackgroundHost {
    private val scope = MainScope()

    val units: Units by lazy { unitsFor(Locale.getDefault(Locale.Category.FORMAT)) }

    val savedAppearance: SavedAppearance by lazy { SavedAppearance(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedHelpImprove: SavedHelpImprove by lazy { SavedHelpImprove(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedRemembers: SavedRemembers by lazy { SavedRemembers(getSharedPreferences("settings", MODE_PRIVATE)) }

    val savedAiConsent: SavedAiConsent by lazy { SavedAiConsent(getSharedPreferences("settings", MODE_PRIVATE)) }

    val debugLog: AndroidDebugLog by lazy { AndroidDebugLog(RollingLogFile(File(filesDir, "logs"))) }

    protected open val geminiRoute: GeminiRoute? get() = GeminiRoute.of(BuildConfig.OTTO_BACKEND_URL, BuildConfig.GEMINI_API_KEY)

    val vendorWiring: VendorWiring by lazy { VendorWiring(geminiRoute) }

    private val clipSets: ClipSets by lazy { ClipSets({ vendorWiring.fixedClips(this, it, voiceLog(debugLog)) }, Random.Default) }

    private val turnModels: TurnModels by lazy { TurnModels(OrtTurnModels(::turnModelBytes), scope) }

    protected open fun turnModelBytes(path: String): ByteArray = assets.open(path).use { it.readBytes() }

    private val garageCopies: SetAsideFolder by lazy { SetAsideFolder(filesDir, "garage-unreadable", Clock.System::now) }

    val garage: SavedGarage by lazy { SavedGarage(GarageStore(FileText(File(filesDir, "garage.json")), garageCopies, debugLog), debugLog) }

    val carPhotos: CarPhotoFolder by lazy { CarPhotoFolder(filesDir) }

    val drives: DriveBook by lazy { DriveBook(DriveFolder(filesDir), debugLog) }

    private val heldAdapter: SavedHold by lazy { SavedHold(FileText(File(filesDir, "held-adapter.json")), debugLog) }

    private val linkGate = LinkGate()

    val bluetoothRequest = BluetoothRequest()

    private val adapterSetup: GarageAdapterSetup by lazy { GarageAdapterSetup(bluetoothRequest, { garage.garage.value }, carWatch.guided::connect) }

    val setupRetry: SetupRetry by lazy { SetupRetry(adapterSetup) }

    private val guestReads: GarageGuestReads by lazy { GarageGuestReads(adapterSetup, { garage.garage.value }, units, carWatch.guided::readGuest, carWatch::callOnGuest, carWatch::callOnOwnCar) }

    private val vinDecoder: VpicVinDecoder by lazy { VpicVinDecoder(OkHttpClient()) }

    val carWatch: CarWatch by lazy {
        CarWatch(
            scope,
            BleRadio(this, debugLog),
            garage,
            heldAdapter,
            linkGate.open,
            linkGate.appShown,
            currentCall.calling,
            Clock.System::now,
            TimeSource.Monotonic,
            ::newCarId,
            vinDecoder,
            drives,
            debugLog,
        )
    }

    protected open val pastCallsWork: CoroutineDispatcher get() = Dispatchers.IO

    val callHistory: CallHistory by lazy {
        val folder = PastCallsFolder(filesDir, pastCallsWork)
        CallHistory(folder.calls, folder.unreadable, Clock.System::now, voiceLog(debugLog))
    }

    protected open val memoryWork: CoroutineDispatcher get() = Dispatchers.IO

    protected open val reachesGemini: Boolean get() = geminiRoute != null

    val callMemory: CallMemory by lazy { if (reachesGemini) storedCallMemory() else NoCallMemory }

    private fun storedCallMemory(): CallMemory {
        val log = voiceLog(debugLog)
        val folder = MemoryFolder(filesDir, memoryWork)
        val book = MemoryBook(folder.memory, folder.unreadable, Clock.System::now, log)
        val knownCars = KnownCars { garage.load().car(it) != null }
        val distil = DistillJob(book, callHistory, vendorWiring.callDistiller(this, log), knownCars, { currentCall.onACall }, log, GarageDiagnosisBook(garage), GarageNameBook(garage))
        return StoredCallMemory(book, distil, knownCars, savedRemembers.on, CoroutineScope(scope.coroutineContext + memoryWork), log)
    }

    val transcriptUploader: TranscriptUploader by lazy {
        TranscriptUploader(callHistory, vendorWiring.transcriptUploads(this), savedHelpImprove.on, voiceLog(debugLog))
    }

    val outcomeUploader: OutcomeUploader by lazy {
        OutcomeUploader(garage, vendorWiring.outcomeUploads(this), savedHelpImprove.on, debugLog)
    }

    private val carTools: CarTools by lazy {
        GarageCarTools(
            { carSnapshot(garage.garage.value, Clock.System.now(), units) },
            { adapterSeen(garage.garage.value, carWatch.state.value, carWatch.scanning.lastRefresh.value) },
            carWatch.live,
            GarageDetailsBook(garage, Clock.System::now, ::newCarId),
            GarageMaintenanceBook(garage, Clock.System::now),
            setupRetry,
            GaragePortLocations(checkedPorts),
            units,
            TimeSource.Monotonic,
            carWatch.reads::freezeFrame,
            carWatch.reads::monitorTests,
            Clock.System::now,
            TimeZone::currentSystemDefault,
            ownCar = { garage.garage.value?.ownCar },
            clearing = carWatch.clearing,
            history = GarageDriveHistory(drives, { garage.garage.value?.ownCar }, units, Clock.System::now, TimeZone::currentSystemDefault),
        )
    }

    val currentCall: CurrentCall by lazy {
        CurrentCall(
            scope,
            { mode, car ->
                setupRetry.newCall()
                phoneCall(this, vendorWiring, carTools, guestReads, clipSets, turnModels, callMemory.recall, debugLog, mode, car, GarageCarChoice(garage), GarageIntroBook(garage), GarageNameBook(garage))
            },
            voiceLog(debugLog),
            cameraShot(this)::delete,
            keep = { if (callHistory.keep(it) == CallSave.Saved) callMemory.kept(it) },
            now = Clock.System::now,
            training = { savedHelpImprove.on.value },
        )
    }

    val homeWarmUp: HomeWarmUp by lazy {
        val log = voiceLog(debugLog)
        HomeWarmUp(vendorWiring.speechPreconnect(this, log), CoroutineScope(scope.coroutineContext + Dispatchers.IO), TimeSource.Monotonic, log)
    }

    val dataDeletion: DataDeletion by lazy {
        DataDeletion(
            vendorWiring.installToken(this),
            vendorWiring.installRemoval(),
            SavedPhoneData(carWatch::letGo, garage, heldAdapter, garageCopies, callHistory, callMemory, debugLog, sharedDebugLog(this), cameraShot(this).file, carPhotos, drives),
            callRunning = { currentCall.call.value?.state?.value?.over == false },
            log = debugLog,
            uploadsHeld = { work -> transcriptUploader.held { outcomeUploader.held(work) } },
            withholdUnsent = {
                val calls = callHistory.withholdDue()
                val outcomes = outcomeUploader.withholdUnsent()
                calls && outcomes
            },
        )
    }

    override val background: BackgroundControls by lazy {
        BackgroundControls(
            work = backgroundWork(currentCall.call, carWatch.state, garage.garage).stateIn(scope, SharingStarted.Eagerly, BackgroundWork.None),
            hangUp = currentCall::end,
            disconnect = carWatch::disconnect,
            log = debugLog,
            gate = linkGate,
        )
    }

    private fun routeDriveAlert(alert: DriveAlert) {
        val make = ownCarMake()
        val inCall = currentCall.alerted(RaisedAlert(alert.toCarAlert(units, make), DriveAlertNotice(alert, ::postUnsaidAlert)))
        postDriveAlert(alert, make, units, debugLog, silent = inCall == AlertInCall.Spoken)
    }

    private fun ownCarMake(): String? = garage.garage.value?.let { saved -> saved.ownCar?.let(saved::car) }?.details?.make

    private fun postUnsaidAlert(alert: DriveAlert, why: AlertUnsaid) {
        debugLog.write(LogTopic.Live, "Otto did not speak the alert (${why.name}), so it shows again with sound")
        postDriveAlert(alert, ownCarMake(), units, debugLog)
    }

    override fun onCreate() {
        super.onCreate()
        scope.launch { linkGate.appShown.filter { it }.collectLatest { VinDecoding(garage, vinDecoder, debugLog).run() } }
        createDriveAlertChannel()
        scope.launch { carWatch.alerts.collect(::routeDriveAlert) }
        if (vendorWiring.uploadsTranscripts) scope.launch(Dispatchers.IO) { transcriptUploader.run() }
        if (vendorWiring.uploadsTranscripts) scope.launch(Dispatchers.IO) { outcomeUploader.run() }
        callMemory.start()
        scope.launch {
            keepServiceStarted(background.work, linkGate.appShown, start = { work -> startOttoService(work, background) }, stopped = background.refusal::clear)
        }
    }
}
