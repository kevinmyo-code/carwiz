package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.garage.CarDeletion
import app.otto.garage.CarForm
import app.otto.garage.CarLeftover
import app.otto.garage.CarWatch
import app.otto.garage.CodesPage
import app.otto.garage.FixFor
import app.otto.garage.Garage
import app.otto.garage.GarageActions
import app.otto.garage.GarageProblem
import app.otto.garage.HotCar
import app.otto.garage.LinkState
import app.otto.garage.LiveBoard
import app.otto.garage.NearbyAdapter
import app.otto.garage.ReadEnd
import app.otto.garage.RepairTap
import app.otto.garage.SavedCar
import app.otto.garage.SavedGarage
import app.otto.garage.ScanState
import app.otto.garage.addByHand
import app.otto.garage.buildFactsTold
import app.otto.garage.deleteService
import app.otto.garage.editDetails
import app.otto.garage.editService
import app.otto.garage.entryName
import app.otto.garage.logService
import app.otto.garage.newCarId
import app.otto.garage.removeBuildSheet
import app.otto.garage.repairTapped
import app.otto.garage.saveBuildSheet
import app.otto.garage.setIntervals
import app.otto.garage.typeVin
import app.otto.graph.RecallTap
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.PrintedSheet
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.model.UserName
import app.otto.storage.CarPhoto
import app.otto.storage.CarPhotoFolder
import app.otto.voice.Photo
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

class GarageViewModel(
    private val saved: SavedGarage,
    private val watch: CarWatch,
    private val carPhotos: CarPhotoFolder,
    deletion: CarDeletion,
) : ViewModel() {
    private val actions = GarageActions(viewModelScope, saved, watch, deletion)
    private val added = MutableStateFlow<CarId?>(null)
    private val logbookChange = MutableStateFlow<LogbookNotice?>(null)
    private var logbookChanges = 0L
    private val photoEdits = MutableStateFlow(0L)
    private val photoTrouble = MutableStateFlow<CarPhotoNotice?>(null)
    private var photoTroubles = 0L

    val garage: StateFlow<Garage?> = saved.garage
    val scan: StateFlow<ScanState> = watch.scanning.state
    val link: StateFlow<LinkState> = watch.state
    val held: StateFlow<NearbyAdapter?> = watch.held.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val hotCar: StateFlow<HotCar?> = watch.hotCar.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val otherCar: StateFlow<SavedCar?> = watch.otherGarageCar.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val garageProblems: StateFlow<List<GarageProblem>> = saved.problems
    val garageNotSaved: StateFlow<Long?> = saved.notSaved
    val memoryNotForgotten: StateFlow<Long?> = actions.notesNotCleared
    val carAdded: StateFlow<CarId?> = added.asStateFlow()
    private val unopened = MutableStateFlow<CarId?>(null)
    val carToOpen: StateFlow<CarId?> = unopened.asStateFlow()
    private val tappedRecall = MutableStateFlow<RecallTap?>(null)
    val recallTapped: StateFlow<RecallTap?> = tappedRecall.asStateFlow()
    val logbookNotice: StateFlow<LogbookNotice?> = logbookChange.asStateFlow()
    val photos: StateFlow<Map<CarId, CarPhoto>> = combine(saved.garage.map { it?.cars.orEmpty().map(SavedCar::id) }.distinctUntilChanged(), photoEdits) { cars, _ -> cars }
        .map { cars -> cars.mapNotNull { car -> carPhotos.photo(car)?.let { car to it } }.toMap() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val photoNotice: StateFlow<CarPhotoNotice?> = photoTrouble.asStateFlow()

    init {
        actions.load()
    }

    fun addByHand(form: CarForm, units: Units) {
        val id = newCarId()
        actions.change({ it.addByHand(id, form, units, Clock.System.now()) }) {
            added.value = id
            unopened.value = id
        }
    }

    fun carOpened(car: CarId) {
        unopened.compareAndSet(car, null)
    }

    fun openRecall(tap: RecallTap) {
        tappedRecall.value = tap
    }

    fun recallOpened(tap: RecallTap) {
        tappedRecall.compareAndSet(tap, null)
    }

    fun carAddedShown(car: CarId) {
        added.compareAndSet(car, null)
    }

    fun garageNotSavedShown(shown: Long) = saved.notSavedShown(shown)

    fun rename(id: CarId, name: String) = actions.change({ it.rename(id, name) })

    fun typeVin(id: CarId, text: String) = actions.change({ it.typeVin(id, text) })

    fun editDetails(id: CarId, start: CarForm, form: CarForm, units: Units) =
        changeLogbook(LogbookChange.DetailsSaved) { it.editDetails(id, start, form, units, Clock.System.now()) }

    fun name(name: UserName) = actions.change({ it.name(name) })

    fun saveBuildSheet(id: CarId, sheet: PrintedSheet) = actions.change({ it.saveBuildSheet(id, sheet, Clock.System.now()).first })

    fun removeBuildSheet(id: CarId) = actions.change({ it.removeBuildSheet(id) })

    fun logService(id: CarId, entry: ServiceEntry, fix: FixFor? = null) =
        changeLogbook(LogbookChange.Logged) { it.logService(id, entry, fix, Clock.System.now(), TimeZone.currentSystemDefault()) }

    fun editService(id: CarId, was: ServiceEntry, entry: ServiceEntry, fix: FixFor? = null) =
        changeLogbook(LogbookChange.Edited) { it.editService(id, was, entry, fix, Clock.System.now(), TimeZone.currentSystemDefault()) }

    fun deleteService(id: CarId, was: ServiceEntry) {
        if (garage.value?.car(id)?.maintenance?.entryNamed(was.entryName) == null) return
        changeLogbook(LogbookChange.Deleted) { it.deleteService(id, was, Clock.System.now(), TimeZone.currentSystemDefault()) }
    }

    fun setIntervals(id: CarId, intervals: Map<ServiceItem, ServiceInterval>) = changeLogbook(LogbookChange.IntervalsSaved) { it.setIntervals(id, intervals) }

    fun saveOdometer(id: CarId, miles: Miles) {
        val told = OdometerReading(miles, Clock.System.now(), OdometerSource.Told)
        val carWins = garage.value?.car(id)?.odometers?.goesByTheCarOver(told) == true
        changeLogbook(if (carWins) LogbookChange.OdometerCarWins else LogbookChange.OdometerSaved) { it.readOdometer(id, told) }
    }

    fun answerRepair(id: CarId, tap: RepairTap, worked: RepairWorked) =
        changeLogbook(tappedChange(tap, worked)) { it.repairTapped(id, tap, worked, Clock.System.now()) }

    fun logbookNoticeGone(shown: LogbookNotice) {
        logbookChange.compareAndSet(shown, null)
    }

    fun delete(id: CarId) = actions.delete(id) { left -> left.forEach { kept -> kept.trouble?.let(::photoFailed) } }

    fun savePhoto(car: CarId, read: suspend () -> Photo) = editPhotos {
        photoAttempt(CarPhotoTrouble.NotSaved) { carPhotos.save(car, read()) }
    }

    fun removePhoto(car: CarId) = editPhotos {
        photoAttempt(CarPhotoTrouble.NotRemoved) { carPhotos.remove(car) }
    }

    private suspend fun photoAttempt(trouble: CarPhotoTrouble, work: suspend () -> Unit) {
        try {
            work()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            photoFailed(trouble)
        }
    }

    fun photoFailed(trouble: CarPhotoTrouble) {
        photoTrouble.value = CarPhotoNotice(trouble, ++photoTroubles)
    }

    fun photoNoticeGone(shown: CarPhotoNotice) {
        photoTrouble.compareAndSet(shown, null)
    }

    fun memoryNoticeGone(shown: Long) = actions.notesNoticeGone(shown)

    fun select(id: CarId) = actions.change({ it.select(id) })

    fun closeBuildOffer(id: CarId) = actions.change({ it.buildFactsTold(id, Clock.System.now()) })

    fun selectAnotherCar() = actions.change(Garage::selectAnotherCar)

    fun dismissGarageProblems() = saved.dismissProblems()

    fun search(target: CarId?) = actions.search(target)

    fun pick(adapter: NearbyAdapter) = actions.pick(adapter)

    fun use(adapter: NearbyAdapter) = actions.use(adapter)

    fun addScannedCar(name: String) = actions.addScannedCar(name)

    fun claimScannedCar(car: CarId) = actions.claimScannedCar(car)

    fun notMine(check: (ReadEnd.Looked) -> Unit) = actions.notMine(check)

    fun dismissScan() = actions.dismissScan()

    fun disconnect() = watch.disconnect()

    fun liveBoard(units: Units): Flow<LiveBoard> = watch.liveBoard(units)

    fun showLive(shown: Boolean) = watch.showLive(shown)

    fun codesPage(car: CarId): CodesPage = watch.codesPage(car, viewModelScope)

    private fun editPhotos(edit: suspend () -> Unit) {
        viewModelScope.launch {
            edit()
            photoEdits.update { it + 1 }
        }
    }

    private fun tappedChange(tap: RepairTap, worked: RepairWorked): LogbookChange = when (worked) {
        RepairWorked.Yes -> if (tap.diagnosis.codes.isEmpty()) LogbookChange.ProblemGone else LogbookChange.CodeGone
        RepairWorked.No -> LogbookChange.ProblemStillThere
        RepairWorked.NotSure -> LogbookChange.RepairUnsure
    }

    private fun changeLogbook(change: LogbookChange, edit: (Garage) -> Garage) =
        actions.change(edit) { logbookChange.value = LogbookNotice(change, ++logbookChanges) }
}

private val CarLeftover.trouble: CarPhotoTrouble?
    get() = when (this) {
        CarLeftover.Photo -> CarPhotoTrouble.NotRemoved
        CarLeftover.Notes, CarLeftover.Drives, CarLeftover.Reports -> null
    }
