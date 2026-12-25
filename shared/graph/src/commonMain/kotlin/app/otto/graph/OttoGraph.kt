package app.otto.graph

import app.otto.backend.AccountLink
import app.otto.backend.AccountState
import app.otto.backend.InstallRemoval
import app.otto.backend.InstallToken
import app.otto.backend.PushRegistrations
import app.otto.cartools.BluetoothRequest
import app.otto.cartools.GarageAdapterSetup
import app.otto.cartools.GarageBuildFactsBook
import app.otto.cartools.GarageCarChoice
import app.otto.cartools.GarageCarTools
import app.otto.cartools.GarageDetailsBook
import app.otto.cartools.GarageDiagnosisBook
import app.otto.cartools.GarageDriveHistory
import app.otto.cartools.GarageGuestReads
import app.otto.cartools.GarageIntroBook
import app.otto.cartools.GarageMaintenanceBook
import app.otto.cartools.GarageNameBook
import app.otto.cartools.GarageOwnCars
import app.otto.cartools.GaragePortLocations
import app.otto.cartools.adapterLinkSeen
import app.otto.cartools.adapterSeen
import app.otto.cartools.callCar
import app.otto.cartools.carSnapshot
import app.otto.cartools.guestScan
import app.otto.garage.AdapterRadio
import app.otto.garage.CarDeletion
import app.otto.garage.CarLeftover
import app.otto.garage.CarWatch
import app.otto.garage.CrashKeeper
import app.otto.garage.DriveBook
import app.otto.garage.GarageStore
import app.otto.garage.LogUploader
import app.otto.garage.LogUploads
import app.otto.garage.OutcomeUploader
import app.otto.garage.OutcomeUploads
import app.otto.garage.PendingLog
import app.otto.garage.ReadEnd
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.garage.SyncedGarage
import app.otto.garage.VinDecoder
import app.otto.garage.VinDecoding
import app.otto.garage.checkedPorts
import app.otto.garage.newCarId
import app.otto.garage.newestReadings
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.sync.AccountSync
import app.otto.sync.SyncState
import app.otto.voice.AppCheckup
import app.otto.voice.AudioMode
import app.otto.voice.CallCar
import app.otto.voice.CallHistory
import app.otto.voice.CallMemory
import app.otto.voice.CallSave
import app.otto.voice.CarTools
import app.otto.voice.CurrentCall
import app.otto.voice.DistillJob
import app.otto.voice.GuestReads
import app.otto.voice.KnownCars
import app.otto.voice.MemoryBook
import app.otto.voice.OttoCall
import app.otto.voice.PastCallDeletion
import app.otto.voice.PhoneSetup
import app.otto.voice.RatingUploader
import app.otto.voice.ReportServer
import app.otto.voice.SettingChange
import app.otto.voice.SetupRetry
import app.otto.voice.StoredCallMemory
import app.otto.voice.StoredForgetDesk
import app.otto.voice.SyncedMemory
import app.otto.voice.TranscriptUploader
import app.otto.voice.TranscriptUploads
import app.otto.voice.TypedReports
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceSetting
import app.otto.voice.check.CarChecker
import app.otto.voice.demo.NoCallMemory
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

class OttoGraph(
    private val scopes: GraphScopes,
    files: PhoneFiles,
    radio: AdapterRadio,
    phone: PhoneSetup,
    appVersion: String,
    private val vinDecoder: VinDecoder,
    private val backend: BackendPorts,
    private val switches: UserSwitches,
    linkOpen: Flow<Boolean>,
    private val appShown: Flow<Boolean>,
    val units: () -> Units,
    newCall: (AudioMode, CallCar, CallParts) -> OttoCall,
    forgetLeftoverShot: () -> Unit,
    carFiles: Map<CarLeftover, suspend (CarId) -> Unit>,
    private val garageLog: DebugLog,
    pendingLog: PendingLog,
    private val voiceLog: VoiceLog,
    suspendsOffScreen: Boolean = false,
) {
    val garage = SavedGarage(GarageStore(files.garage, files.garageSetAside, garageLog), garageLog)

    val heldAdapter = SavedHold(files.heldAdapter, garageLog)

    val drives = DriveBook(files.drives, garageLog)

    val bluetoothRequest = BluetoothRequest()

    val callHistory = CallHistory(files.pastCalls, files.pastCallsUnreadable, Clock.System::now, voiceLog, sendsRatings = { switches.helpImprove.value })

    private val crashes = CrashKeeper(pendingLog, files.crash)

    val logUploader = LogUploader(pendingLog, backend.logs, switches.helpImprove, appShown, garageLog, crashes)

    val transcriptUploader = TranscriptUploader(callHistory, LogsGoWithTranscripts(backend.transcripts, logUploader), switches.helpImprove, voiceLog)

    private val ratingUploader = RatingUploader(callHistory, backend.transcripts, switches.helpImprove, voiceLog)

    val outcomeUploader = OutcomeUploader(garage, CasesNameSharedCalls(backend.outcomes, callHistory), drives::newestReadings, switches.helpImprove, garageLog)

    private val reportOutbox = ReportOutbox(backend.reports, files.unsentReports, Clock.System::now, voiceLog)

    val reports = TypedReports(reportOutbox, voiceLog)

    val pushToken = MutableStateFlow<String?>(null)

    private val pushSync = PushSync(backend.push, pushToken, garage.garage, switches.recallAlerts, { TimeZone.currentSystemDefault().id }, garageLog)

    val knownCars = KnownCars { garage.load().car(it) != null }

    private val remembered: Remembering? = files.memory?.let { memory ->
        val book = MemoryBook(memory.file, memory.unreadable, Clock.System::now, voiceLog)
        val distil = DistillJob(book, callHistory, memory.distiller, knownCars, { currentCall.onACall }, voiceLog, GarageDiagnosisBook(garage), GarageNameBook(garage))
        Remembering(StoredCallMemory(book, distil, knownCars, switches.remembers, scopes.work, voiceLog), SyncedMemory(book, GarageAccountCars(garage), voiceLog))
    }

    val screenDesk = ScreenDesk()

    val callMemory: CallMemory = remembered?.calls ?: NoCallMemory

    val carDeletion = CarDeletion(garage, drives, callMemory::forgetCar, carFiles, garageLog)

    val pastCallDeletion = PastCallDeletion(transcriptUploader, callMemory)

    val currentCall: CurrentCall = CurrentCall(
        scopes.calls,
        { mode, car ->
            bluetoothRequest.newCall()
            setupRetry.newCall()
            newCall(mode, car, callParts)
        },
        voiceLog,
        forgetLeftoverShot,
        keep = { if (callHistory.keep(it) == CallSave.Saved) callMemory.kept(it) },
        now = Clock.System::now,
        training = { switches.helpImprove.value },
        appVersion = appVersion,
    )

    val carWatch = CarWatch(
        scopes.screen,
        radio,
        garage,
        heldAdapter,
        linkOpen,
        appShown,
        currentCall.calling,
        Clock.System::now,
        TimeSource.Monotonic,
        ::newCarId,
        vinDecoder,
        drives,
        garageLog,
        suspendsOffScreen,
    )

    val carChecks = OwnCarChecks(garage, carWatch, units, backend.knowledge, currentCall.calling.stateIn(scopes.screen, SharingStarted.Eagerly, false))

    private val adapterSetup = GarageAdapterSetup(bluetoothRequest, phone.kind, { garage.garage.value }, carWatch.guided::connect)

    val setupRetry = SetupRetry(adapterSetup)

    private val guestReads: GuestReads =
        GarageGuestReads(adapterSetup, { garage.garage.value }, units, carWatch.guided::readGuest, carWatch::callOnGuest, carWatch::callOnOwnCar, carWatch::confirmInGuest, carWatch::isInGuest, vinDecoder)

    val carChecker = CarChecker(scopes.screen, guestReads, backend.knowledge, voiceLog)

    private val carTools: CarTools = GarageCarTools(
        { carSnapshot(garage.garage.value, Clock.System.now(), units()) },
        { adapterSeen(garage.garage.value, carWatch.state.value, carWatch.adapterPlace()) },
        carWatch.live,
        GarageDetailsBook(garage, Clock.System::now, ::newCarId),
        GarageMaintenanceBook(garage, Clock.System::now, TimeZone::currentSystemDefault),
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
        ownCars = GarageOwnCars(garage, carDeletion, carWatch.scanning, ::newCarId, units),
        checkup = AppCheckup(phone) { adapterLinkSeen(carWatch.state.value, carWatch.drops.all) },
    )

    private val callParts = CallParts(carTools, guestReads, carChecker, callMemory.recall, GarageCarChoice(garage), GarageIntroBook(garage), GarageNameBook(garage), GarageBuildFactsBook(garage, Clock.System::now), GraphAppControl(scopes.screen, screenDesk, switches, garage.garage::value, carWatch), StoredForgetDesk(callMemory, callHistory, pastCallDeletion, { garage.garage.value?.car(it)?.name }, scopes.work), reportOutbox)

    fun callCar(): CallCar = garage.garage.value?.callCar(carChecker.guest) ?: CallCar.Garage

    fun checkInstead(looked: ReadEnd.Looked): CallCar = CallCar.Guest(carChecker.startWith(guestScan(looked.scan, looked.decode, units())))

    fun driveAlerts(post: DriveAlertPost): DriveAlerts = DriveAlerts(carWatch.alerts, currentCall::alerted, carWatch.heat, { carWatch.carOnAdapter()?.let { AlertedCar(it.name, it.details.make) } }, units, switches.carAlerts, post, garageLog)

    fun dataDeletion(token: InstallToken, server: InstallRemoval, sync: PhoneSync?, own: OwnFiles, io: CoroutineDispatcher): DataDeletion = DataDeletion(
        token,
        server,
        SavedPhoneData(carWatch::letGo, carChecker::startOver, heldAdapter, garage, callMemory, callHistory, drives, crashes, reportOutbox, { sync?.forgetAccount() }, own, garageLog),
        GraphUploads(callHistory, transcriptUploader, ratingUploader, outcomeUploader, logUploader, reportOutbox, sync),
        callRunning = { currentCall.onACall },
        garage.onAnAccount,
        garageLog,
        io,
    )

    fun appUpdates(build: Int, ports: UpdatePorts): AppUpdates =
        AppUpdates(build, ports, appShown, combine(currentCall.calling, carWatch.maybeDriving) { calling, driving -> calling || driving }, voiceLog)

    fun phoneSync(build: Int, account: AccountLink, ports: SyncPorts): PhoneSync {
        val stores = listOfNotNull(SyncedGarage(garage, garageLog, carDeletion::forgetLeftovers), remembered?.synced)
        val signedIn = account.state.map { it is AccountState.SignedIn }.stateIn(scopes.work, SharingStarted.Eagerly, account.state.value is AccountState.SignedIn)
        val sync = AccountSync(stores, ports.server, ports.cipher, build.toString(), signedIn, appShown, currentCall.calling, account::refresh, voiceLog::write)
        val nameDue = combine(signedIn, sync.state, appShown, currentCall.calling, garage.garage) { on, state, shown, calling, saved ->
            saved?.userName.takeIf { on && state in agreesOnNames && shown && !calling }
        }
        return PhoneSync(account, sync, nameDue.distinctUntilChanged().filterNotNull().map { }, scopes.work.coroutineContext.minusKey(Job))
    }

    fun start() {
        scopes.screen.launch { appShown.filter { it }.collectLatest { VinDecoding(garage, vinDecoder, garageLog).run() } }
        scopes.screen.launch { currentCall.calling.collectLatest { onACall -> if (onACall) carWatch.otherCar.filterNotNull().collect { currentCall.carMoved() } } }
        callMemory.start()
        if (backend.reachable) scopes.work.launch { transcriptUploader.run() }
        if (backend.reachable) scopes.work.launch { ratingUploader.run() }
        if (backend.reachable) scopes.work.launch { outcomeUploader.run() }
        if (backend.reachable) scopes.work.launch { appShown.filter { it }.collectLatest { reportOutbox.run() } }
        if (backend.reachable) logUploader.start(scopes.work)
        if (backend.reachable) scopes.work.launch { garage.load(); pushSync.run() }
    }
}

private val agreesOnNames = setOf(SyncState.InStep, SyncState.Full)

private class Remembering(val calls: CallMemory, val synced: SyncedMemory)

class GraphScopes(val screen: CoroutineScope, val calls: CoroutineScope, val work: CoroutineScope)

class BackendPorts(
    val reachable: Boolean,
    val transcripts: TranscriptUploads,
    val outcomes: OutcomeUploads,
    val logs: LogUploads,
    val reports: ReportServer,
    val push: PushRegistrations,
    val knowledge: VehicleKnowledge,
)

class UserSwitches(
    val remembers: StateFlow<Boolean>,
    val helpImprove: StateFlow<Boolean>,
    val recallAlerts: StateFlow<Boolean>,
    val carAlerts: StateFlow<Boolean>,
    val voice: VoiceSetting,
    val choose: (SettingChange) -> Unit,
)
