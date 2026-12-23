package app.otto.ios

import app.otto.cartools.FrameLookup
import app.otto.cartools.frameFor
import app.otto.garage.CarForm
import app.otto.garage.CarLeftover
import app.otto.garage.Garage
import app.otto.garage.GarageActions
import app.otto.garage.HistoryShare
import app.otto.garage.IntervalFormRead
import app.otto.garage.LogbookFormRead
import app.otto.garage.OdometerFormRead
import app.otto.garage.RadioPermission
import app.otto.garage.ReadEnd
import app.otto.garage.ScanShare
import app.otto.garage.TypedVin
import app.otto.garage.addByHand
import app.otto.garage.buildFactsTold
import app.otto.garage.checkBuildSheet
import app.otto.garage.deleteService
import app.otto.garage.detailsForm
import app.otto.garage.edit
import app.otto.garage.editDetails
import app.otto.garage.editService
import app.otto.garage.entryName
import app.otto.garage.hasVinOf
import app.otto.garage.intervalDistances
import app.otto.garage.intervals
import app.otto.garage.lastScanGuesses
import app.otto.garage.logService
import app.otto.garage.model3d.CarPaint
import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.paint
import app.otto.garage.model3d.showPhotoInstead
import app.otto.garage.newCarId
import app.otto.garage.read
import app.otto.garage.readOdometerForm
import app.otto.garage.readTypedVin
import app.otto.garage.removeBuildSheet
import app.otto.garage.repairTapped
import app.otto.garage.saveBuildSheet
import app.otto.garage.setIntervals
import app.otto.garage.trend
import app.otto.garage.typeVin
import app.otto.garage.wrong
import app.otto.garage.wrongSince
import app.otto.graph.OttoGraph
import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.model.OdometerCheck
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.RepairWorked
import app.otto.model.Units
import app.otto.model.UserName
import app.otto.obd.DtcCode
import app.otto.obd.LogTopic
import app.otto.voice.TOAST_SHOWN_FOR
import kotlin.time.Clock
import kotlin.time.DurationUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import platform.Foundation.NSData

class PhoneGarage internal constructor(
    graph: OttoGraph,
    private val scope: CoroutineScope,
    private val radio: CoreBluetoothRadio,
    private val notifications: NotificationPrompt,
    private val shown: MutableStateFlow<Boolean>,
    private val photos: CarPhotos,
    private val openIssues: Flow<Map<CarId, List<String>>>,
) {
    private val saved = graph.garage
    private val watch = graph.carWatch
    private val drives = graph.drives
    private val actions = GarageActions(scope, saved, watch, graph.carDeletion)
    private val unitsNow = graph.units
    private val units: Units get() = unitsNow()
    private val callUp = graph.currentCall.calling
    internal val carNames: Flow<Map<CarId, String>> = saved.garage.filterNotNull().map { garage -> garage.cars.associate { it.id to it.name } }
    internal val userName: Flow<String?> = saved.garage.map { (it?.userName as? UserName.Known)?.text }

    val distanceSymbol: String get() = units.distance.symbol

    val toastShownForSeconds: Double = TOAST_SHOWN_FOR.toDouble(DurationUnit.SECONDS)

    init {
        actions.load()
    }

    fun shown(on: Boolean) {
        shown.value = on
    }

    fun watch(onChange: (GaragePageView) -> Unit): CallWatch = CallWatch(
        scope.launch {
            val inputs = combine(saved.garage.filterNotNull(), watch.state, watch.held, watch.scanning.state, saved.problems, ::GarageInputs)
            val notices = combine(actions.notesNotCleared, saved.notSaved, ::GarageNotices)
            combine(inputs, callUp, notices, openIssues) { now, calling, told, issues -> garagePage(now, calling, told, issues, Clock.System.now(), units) }.collect { onChange(it) }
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

    fun detailsForm(car: GarageCarView): CarDetailsFields? = saved.garage.value?.car(car.id)?.let { CarDetailsFields(it.detailsForm()) }

    fun wrongDetails(start: CarDetailsFields, fields: CarDetailsFields): List<String> = fields.form().wrongSince(start.form()).map { it.name }

    fun editDetails(car: GarageCarView, start: CarDetailsFields, fields: CarDetailsFields) =
        edit { it.editDetails(car.id, start.form(), fields.form(), units, Clock.System.now()) }

    internal fun nameUser(name: UserName) = edit { it.name(name) }

    fun wrongLogbookFields(fields: LogbookFields): List<String> = wrongNames(fields.form().read(today(), units))

    fun logService(car: GarageCarView, fields: LogbookFields) {
        val logged = ready(fields.form().read(today(), units))
        edit { it.logService(car.id, logged.entry, logged.fix, Clock.System.now(), TimeZone.currentSystemDefault()) }
    }

    fun wrongLogbookEdit(entry: StoredEntryView, start: LogbookFields, fields: LogbookFields): List<String> =
        wrongNames(fields.form().edit(entry.entry, start.form(), today(), units))

    fun editService(car: GarageCarView, entry: StoredEntryView, start: LogbookFields, fields: LogbookFields): String {
        val edited = ready(fields.form().edit(entry.entry, start.form(), today(), units))
        edit { it.editService(car.id, entry.entry, edited.entry, edited.fix, Clock.System.now(), TimeZone.currentSystemDefault()) }
        return edited.entry.entryName.value
    }

    fun deleteService(car: GarageCarView, entry: StoredEntryView) =
        edit { it.deleteService(car.id, entry.entry, Clock.System.now(), TimeZone.currentSystemDefault()) }

    fun sharedScan(car: GarageCarView, vin: Boolean, guesses: Boolean): SharedScanView? =
        saved.garage.value?.car(car.id)?.let { sharedScanView(it, ScanShare(vin, guesses), units) }

    fun hasGuessToShare(car: GarageCarView): Boolean = saved.garage.value?.car(car.id)?.lastScanGuesses()?.isNotEmpty() == true

    fun sharedHistory(car: GarageCarView, vin: Boolean, health: Boolean, details: Boolean): SharedHistoryView? =
        saved.garage.value?.car(car.id)?.let { sharedHistoryView(it, HistoryShare(vin, health, details), units, Clock.System.now()) }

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

    fun answerRepair(car: GarageCarView, tap: RepairTapView, worked: RepairWorked) = edit { it.repairTapped(car.id, tap.tap, worked, Clock.System.now()) }

    private fun readOdometer(car: GarageCarView, typed: String): OdometerFormRead =
        readOdometerForm(typed, saved.garage.value?.car(car.id)?.odometers?.lastRead, units, Clock.System.now())

    fun select(car: GarageCarView) = edit { it.select(car.id) }

    fun rename(car: GarageCarView, name: String) = edit { it.rename(car.id, name.trim()) }

    fun vinCheck(car: GarageCarView, typed: String): String = when (saved.garage.value?.readTypedVin(car.id, typed)) {
        null, TypedVin.Empty -> "Empty"
        TypedVin.NotAVin -> "NotAVin"
        TypedVin.InGarage -> "InGarage"
        is TypedVin.Ready -> "CanSave"
    }

    fun typeVin(car: GarageCarView, typed: String) = edit { it.typeVin(car.id, typed) }

    fun closeBuildOffer(car: GarageCarView) = edit { it.buildFactsTold(car.id, Clock.System.now()) }

    fun anotherCarsSheet(car: GarageCarView, read: ReadSheetView): AnotherCarsSheetView? =
        saved.garage.value?.checkBuildSheet(car.id, read.sheet)?.let(::anotherCarsSheetView)

    fun saveBuildSheet(car: GarageCarView, read: ReadSheetView) = edit { it.saveBuildSheet(car.id, read.sheet, Clock.System.now()).first }

    fun removeBuildSheet(car: GarageCarView) = edit { it.removeBuildSheet(car.id) }

    fun selectAnotherCar() = edit(Garage::selectAnotherCar)

    fun paint(car: GarageCarView, paint: CarPaintView) = edit { it.paint(car.id, CarPaint.valueOf(paint.id)) }

    fun showPhotoInstead(car: GarageCarView, instead: Boolean) = edit { it.showPhotoInstead(car.id, instead) }

    fun partHistory(car: GarageCarView, spot: String): PartHistoryView? {
        val tapped = CarSpot.of(spot) ?: return null
        return saved.garage.value?.car(car.id)?.let { partHistoryView(it, tapped, Clock.System.now(), units) }
    }

    fun delete(car: GarageCarView, onPhotoLeft: () -> Unit) = actions.delete(car.id) { left -> if (CarLeftover.Photo in left) onPhotoLeft() }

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

    fun notesNoticeGone(shown: Long) = actions.notesNoticeGone(shown)

    fun notSavedGone(shown: Long) = saved.notSavedShown(shown)

    fun dismissProblems() = saved.dismissProblems()

    fun scan(target: GarageCarView?) = actions.search(target?.id) {
        if (radio.permission() == RadioPermission.NotAsked) radio.ask()
        notifications.ask()
    }

    fun pick(adapter: FoundAdapterView) = actions.pick(adapter.adapter)

    fun use(adapter: FoundAdapterView) = actions.use(adapter.adapter)

    fun dismissScan() = actions.dismissScan()

    fun addScannedCar(name: String) = actions.addScannedCar(name.trim())

    fun claimScannedCar(car: CouldBeCarView) = actions.claimScannedCar(car.id)

    fun disconnect() = watch.disconnect()

    fun openLive(onChange: (LiveBoardView) -> Unit): OpenLive =
        OpenLive(watch, units, CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job])), onChange)

    internal fun openCodes(car: GarageCarView, scope: CoroutineScope, onChange: (CodesStepView) -> Unit): OpenCodes =
        OpenCodes(watch.codesPage(car.id, scope), saved.garage.value?.car(car.id)?.details?.make, scope, onChange)

    internal fun notMine(start: (ReadEnd.Looked) -> Unit) = actions.notMine(start)

    private fun edit(change: (Garage) -> Garage) = actions.change(change)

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
