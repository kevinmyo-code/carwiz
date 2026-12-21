package app.otto.ios

import app.otto.cartools.FrameLookup
import app.otto.cartools.callCar
import app.otto.cartools.frameFor
import app.otto.cartools.guestCall
import app.otto.garage.CarForm
import app.otto.garage.Garage
import app.otto.garage.IntervalFormRead
import app.otto.garage.LogbookFormRead
import app.otto.garage.LogbookShare
import app.otto.garage.OdometerFormRead
import app.otto.garage.RadioPermission
import app.otto.garage.ScanState
import app.otto.garage.addByHand
import app.otto.garage.deleteService
import app.otto.garage.edit
import app.otto.garage.editService
import app.otto.garage.hasVinOf
import app.otto.garage.intervalDistances
import app.otto.garage.intervals
import app.otto.garage.logService
import app.otto.garage.newCarId
import app.otto.garage.read
import app.otto.garage.readOdometerForm
import app.otto.garage.setIntervals
import app.otto.garage.trend
import app.otto.garage.wrong
import app.otto.graph.OttoGraph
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
import app.otto.voice.TOAST_SHOWN_FOR
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import platform.Foundation.NSData

class PhoneGarage internal constructor(
    graph: OttoGraph,
    private val scope: CoroutineScope,
    private val radio: CoreBluetoothRadio,
    private val shown: MutableStateFlow<Boolean>,
    private val photos: CarPhotos,
    private val openIssues: Flow<Map<CarId, List<String>>>,
    private val log: DebugLog,
) {
    private val notesNotCleared = MutableStateFlow<Long?>(null)
    private var forgetsFailed = 0L
    private var scanWork: Job? = null
    private val saved = graph.garage
    private val watch = graph.carWatch
    private val drives = graph.drives
    private val unitsNow = graph.units
    private val units: Units get() = unitsNow()
    private val callUp = graph.currentCall.calling
    private val forgetCar = graph.callMemory::forgetCar
    internal val carNames: Flow<Map<CarId, String>> = saved.garage.filterNotNull().map { garage -> garage.cars.associate { it.id to it.name } }

    val distanceSymbol: String get() = units.distance.symbol

    val toastShownForSeconds: Double = TOAST_SHOWN_FOR.toDouble(DurationUnit.SECONDS)

    init {
        scope.launch { saved.load() }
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

    fun wrongFields(name: String, vin: String, make: String, model: String, year: String, engine: String, fuel: String?, odometer: String): List<String> {
        val form = handForm(name, vin, make, model, year, engine, fuel, odometer)
        val known = if (saved.garage.value?.hasVinOf(form) == true) listOf(VIN_IN_GARAGE) else emptyList()
        return form.wrong().map { it.name } + known
    }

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

    val intervalDistanceLeast: Int get() = intervalDistances(units).first

    val intervalDistanceMost: Int get() = intervalDistances(units).last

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
        const val EMPTY_INTERVAL = "Empty"
        const val VIN_IN_GARAGE = "VinInGarage"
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
