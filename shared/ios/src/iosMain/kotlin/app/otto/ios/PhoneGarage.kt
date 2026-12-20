package app.otto.ios

import app.otto.cartools.BluetoothRequest
import app.otto.cartools.FrameLookup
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
import app.otto.cartools.callCar
import app.otto.cartools.carSnapshot
import app.otto.cartools.frameFor
import app.otto.cartools.guestCall
import app.otto.garage.CarForm
import app.otto.garage.CarWatch
import app.otto.garage.DRIVE_FOLDER
import app.otto.garage.DriveBook
import app.otto.garage.Garage
import app.otto.garage.GarageStore
import app.otto.garage.IntervalFormRead
import app.otto.garage.LogbookFormRead
import app.otto.garage.LogbookShare
import app.otto.garage.OdometerFormRead
import app.otto.garage.RadioPermission
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.garage.ScanState
import app.otto.garage.VinDecoder
import app.otto.garage.VinDecoding
import app.otto.garage.addByHand
import app.otto.garage.checkedPorts
import app.otto.garage.deleteService
import app.otto.garage.edit
import app.otto.garage.editService
import app.otto.garage.intervalDistances
import app.otto.garage.intervals
import app.otto.garage.logService
import app.otto.garage.read
import app.otto.garage.readOdometerForm
import app.otto.garage.setIntervals
import app.otto.garage.trend
import app.otto.garage.wrong
import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.model.OdometerCheck
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import app.otto.obd.LogTopic
import app.otto.voice.CallCar
import app.otto.voice.CarChoice
import app.otto.voice.CarTools
import app.otto.voice.GuestReads
import app.otto.voice.IntroBook
import app.otto.voice.DiagnosisBook
import app.otto.voice.NameBook
import app.otto.voice.KnownCars
import app.otto.voice.SetupRetry
import app.otto.voice.TOAST_SHOWN_FOR
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlin.time.TimeSource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import platform.Foundation.NSData

class PhoneGarage internal constructor(
    private val scope: CoroutineScope,
    private val callUp: Flow<Boolean>,
    private val units: Units,
    private val forgetCar: suspend (CarId) -> Boolean,
    private val openIssues: Flow<Map<CarId, List<String>>>,
    decoder: VinDecoder,
    private val log: DebugLog,
) {
    private val shown = MutableStateFlow(false)
    private val notesNotCleared = MutableStateFlow<Long?>(null)
    private var forgetsFailed = 0L
    private var scanWork: Job? = null
    private val folder = PhoneFolder.backedUp(GARAGE)
    private val photos = CarPhotos(folder)
    private val drives = DriveBook(PhoneDriveFolder(PhoneFolder.unbackedUp(DRIVE_FOLDER)), log)
    internal val saved = SavedGarage(GarageStore(FoundationTextFile(folder, "garage.json"), FoundationUnreadableCopy(folder, UNREADABLE), log), log)
    internal val radio = CoreBluetoothRadio(log)
    private val watch = CarWatch(
        scope,
        radio,
        saved,
        SavedHold(FoundationTextFile(folder, "held-adapter.json"), log),
        shown,
        shown,
        callUp,
        Clock.System::now,
        TimeSource.Monotonic,
        ::newCarId,
        decoder,
        drives,
        log,
    )
    internal val bluetooth = BluetoothRequest()
    private val setup = GarageAdapterSetup(bluetooth, { saved.garage.value }, watch.guided::connect)
    internal val setupRetry = SetupRetry(setup)
    internal val guestReads: GuestReads = GarageGuestReads(setup, { saved.garage.value }, units, watch.guided::readGuest, watch::callOnGuest, watch::callOnOwnCar)
    internal val knownCars = KnownCars { saved.load().car(it) != null }
    internal val choice: CarChoice = GarageCarChoice(saved)
    internal val intro: IntroBook = GarageIntroBook(saved)
    internal val names: NameBook = GarageNameBook(saved)
    internal val diagnoses: DiagnosisBook = GarageDiagnosisBook(saved)
    internal val carNames: Flow<Map<CarId, String>> = saved.garage.filterNotNull().map { garage -> garage.cars.associate { it.id to it.name } }
    internal val carTools: CarTools = GarageCarTools(
        { carSnapshot(saved.garage.value, Clock.System.now(), units) },
        { adapterSeen(saved.garage.value, watch.state.value, watch.scanning.lastRefresh.value) },
        watch.live,
        GarageDetailsBook(saved, Clock.System::now, ::newCarId),
        GarageMaintenanceBook(saved, Clock.System::now),
        setupRetry,
        GaragePortLocations(checkedPorts),
        units,
        TimeSource.Monotonic,
        watch.reads::freezeFrame,
        watch.reads::monitorTests,
        Clock.System::now,
        TimeZone::currentSystemDefault,
        ownCar = { saved.garage.value?.ownCar },
        clearing = watch.clearing,
        history = GarageDriveHistory(drives, { saved.garage.value?.ownCar }, units, Clock.System::now, TimeZone::currentSystemDefault),
    )

    val distanceSymbol: String = units.distance.symbol

    val toastShownForSeconds: Double = TOAST_SHOWN_FOR.toDouble(DurationUnit.SECONDS)

    init {
        scope.launch { saved.load() }
        scope.launch { shown.filter { it }.collectLatest { VinDecoding(saved, decoder, log).run() } }
    }

    internal fun callCar(): CallCar = saved.garage.value?.callCar() ?: CallCar.Garage

    fun shown(on: Boolean) {
        shown.value = on
    }

    fun watch(onChange: (GaragePageView) -> Unit): CallWatch = CallWatch(
        scope.launch {
            val inputs = combine(saved.garage.filterNotNull(), watch.state, watch.held, watch.scanning.state, saved.problems, ::GarageInputs)
            combine(inputs, callUp, notesNotCleared, openIssues) { now, calling, notes, issues -> garagePage(now, calling, notes, issues, Clock.System.now(), units) }.collect { onChange(it) }
        },
    )

    fun wrongFields(name: String, vin: String, make: String, model: String, year: String, engine: String, fuel: String?, odometer: String): List<String> =
        handForm(name, vin, make, model, year, engine, fuel, odometer).wrong().map { it.name }

    fun addByHand(name: String, vin: String, make: String, model: String, year: String, engine: String, fuel: String?, odometer: String): String {
        val id = newCarId()
        val form = handForm(name, vin, make, model, year, engine, fuel, odometer)
        edit { it.addByHand(id, form, units, Clock.System.now()) }
        return id.value
    }

    fun wrongLogbookFields(fields: LogbookFields): List<String> = wrongNames(fields.form().read(today(), units))

    fun logService(car: GarageCarView, fields: LogbookFields) {
        val logged = ready(fields.form().read(today(), units))
        edit { it.logService(car.id, logged.entry, logged.fix) }
    }

    fun wrongLogbookEdit(entry: StoredEntryView, start: LogbookFields, fields: LogbookFields): List<String> =
        wrongNames(fields.form().edit(entry.entry, start.form(), today(), units))

    fun editService(car: GarageCarView, entry: StoredEntryView, start: LogbookFields, fields: LogbookFields) {
        val edited = ready(fields.form().edit(entry.entry, start.form(), today(), units)).entry
        edit { it.editService(car.id, entry.at, edited) }
    }

    fun deleteService(car: GarageCarView, entry: StoredEntryView) = edit { it.deleteService(car.id, entry.at) }

    fun sharedLogbook(car: GarageCarView, vin: Boolean, details: Boolean, codes: Boolean): SharedLogbookView? =
        saved.garage.value?.car(car.id)?.let { sharedLogbookView(it, LogbookShare(vin, details, codes), units, Clock.System.now()) }

    val intervalDistanceLeast: Int = intervalDistances(units).first

    val intervalDistanceMost: Int = intervalDistances(units).last

    fun intervalProblems(fields: IntervalFields): List<String> = when (val read = fields.form().read(units)) {
        is IntervalFormRead.Ready -> emptyList()
        IntervalFormRead.Empty -> listOf(EMPTY_INTERVAL)
        is IntervalFormRead.Wrong -> read.fields.map { it.name }
    }

    fun saveIntervals(car: GarageCarView, fields: List<IntervalFields>) {
        val intervals = checkNotNull(fields.associate { it.serviceItem() to it.form() }.intervals(units)) { "the service intervals have fields that do not read" }
        edit { it.setIntervals(car.id, intervals) }
    }

    fun odometerCheck(car: GarageCarView, typed: String): String = when (val read = readOdometer(car, typed)) {
        OdometerFormRead.Empty -> "Empty"
        OdometerFormRead.Wrong -> "Wrong"
        is OdometerFormRead.Ready -> when (read.check) {
            OdometerCheck.Plausible, OdometerCheck.FirstReadingTooHigh -> "Plausible"
            is OdometerCheck.FarBelowLast -> "FarBelowLast"
            is OdometerCheck.TooFarAboveLast -> "TooFarAboveLast"
        }
    }

    fun saveOdometer(car: GarageCarView, typed: String) {
        val read = readOdometer(car, typed)
        check(read is OdometerFormRead.Ready) { "the odometer does not read: $read" }
        edit { it.readOdometer(car.id, OdometerReading(read.miles, Clock.System.now(), OdometerSource.Told)) }
    }

    private fun readOdometer(car: GarageCarView, typed: String): OdometerFormRead =
        readOdometerForm(typed, saved.garage.value?.car(car.id)?.odometers?.current, units, Clock.System.now())

    fun select(car: GarageCarView) = edit { it.select(car.id) }

    fun rename(car: GarageCarView, name: String) = edit { it.rename(car.id, name.trim()) }

    fun selectAnotherCar() = edit(Garage::selectAnotherCar)

    fun delete(car: GarageCarView) {
        scope.launch {
            saved.update { it.delete(car.id) }
            if (!forgetCar(car.id)) notesNotCleared.value = ++forgetsFailed
            withContext(Dispatchers.IO) { removePhotoOfDeleted(car.id) }
            drives.forget(car.id)
        }
    }

    fun photo(car: GarageCarView): String? = photos.existing(car.id)

    @Throws(IllegalStateException::class)
    fun savePhoto(car: GarageCarView, jpeg: NSData) = photos.save(car.id, jpeg)

    @Throws(IllegalStateException::class)
    fun removePhoto(car: GarageCarView) = photos.remove(car.id)

    internal fun openDriveHistory(car: GarageCarView, scope: CoroutineScope, onChange: (DriveHistoryPageView) -> Unit): OpenDriveHistory =
        OpenDriveHistory(drives, car.id, units, scope, onChange)

    internal fun frameTrend(car: GarageCarView, code: String, scope: CoroutineScope, onLoaded: (FrameTrendView) -> Unit): CallWatch = CallWatch(
        scope.launch {
            val saved = saved.garage.value?.car(car.id) ?: return@launch
            val dtc = DtcCode.parse(code) ?: return@launch
            val reading = (saved.frameFor(dtc, units) as? FrameLookup.Saved)?.sheet?.trendReading ?: return@launch
            val zone = TimeZone.currentSystemDefault()
            drives.trend(saved, dtc, reading, Clock.System.todayIn(zone), zone)?.let { onLoaded(frameTrendView(it)) }
        },
    )

    fun notesNoticeGone(shown: Long) {
        notesNotCleared.compareAndSet(shown, null)
    }

    fun dismissProblems() = saved.dismissProblems()

    fun scan() {
        scanWork?.cancel()
        scanWork = scope.launch {
            if (radio.permission() == RadioPermission.NotAsked) radio.ask()
            watch.scanning.search(null)
        }
    }

    fun pick(adapter: FoundAdapterView) {
        val searching = watch.scanning.state.value as? ScanState.Searching ?: return
        scanWork?.cancel()
        scanWork = scope.launch { watch.scanning.read(adapter.adapter, searching.target) }
    }

    fun use(adapter: FoundAdapterView) {
        scanWork?.cancel()
        scope.launch { watch.use(adapter.adapter) }
    }

    fun dismissScan() {
        if (watch.scanning.state.value is ScanState.ReadingCar) return
        scanWork?.cancel()
        scope.launch { watch.scanning.dismiss() }
    }

    fun addScannedCar(name: String) {
        scope.launch { watch.scanning.addCar(name.trim()) }
    }

    fun claimScannedCar(car: CouldBeCarView) {
        scope.launch { watch.scanning.claim(car.id) }
    }

    fun disconnect() = watch.disconnect()

    fun openLive(onChange: (LiveBoardView) -> Unit): OpenLive =
        OpenLive(watch, units, CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job])), onChange)

    internal fun notMine(start: (CallCar) -> Unit) {
        scope.launch { watch.scanning.notMine()?.let { start(guestCall(it, units)) } }
    }

    private fun removePhotoOfDeleted(car: CarId) {
        try {
            photos.remove(car)
        } catch (e: IllegalStateException) {
            log.write(LogTopic.Garage, "photo of deleted car not removed: ${e.message}")
        }
    }

    private fun edit(change: (Garage) -> Garage) {
        scope.launch { saved.update(change) }
    }

    private companion object {
        const val GARAGE = "garage"
        const val UNREADABLE = "unreadable.json"
        const val EMPTY_INTERVAL = "Empty"
    }
}

private fun handForm(name: String, vin: String, make: String, model: String, year: String, engine: String, fuel: String?, odometer: String): CarForm =
    CarForm(name, vin, make, model, year, engine, Fuel.entries.firstOrNull { it.name == fuel }, odometer)

private fun wrongNames(read: LogbookFormRead): List<String> = when (read) {
    is LogbookFormRead.Ready -> emptyList()
    is LogbookFormRead.Wrong -> read.fields.map { it.name }
}

private fun ready(read: LogbookFormRead): LogbookFormRead.Ready {
    check(read is LogbookFormRead.Ready) { "the logbook entry has fields that do not read: $read" }
    return read
}

private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

@OptIn(ExperimentalUuidApi::class)
private fun newCarId(): CarId = CarId(Uuid.random().toString())
