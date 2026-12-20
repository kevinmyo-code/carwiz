package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.garage.newCarId
import app.otto.garage.CarForm
import app.otto.garage.CarWatch
import app.otto.garage.DriveBook
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.LiveBoard
import app.otto.garage.FixFor
import app.otto.garage.GarageProblem
import app.otto.garage.NearbyAdapter
import app.otto.garage.ReadEnd
import app.otto.garage.SavedGarage
import app.otto.garage.addByHand
import app.otto.garage.deleteService
import app.otto.garage.editService
import app.otto.garage.setIntervals
import app.otto.garage.logService
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.ServiceInterval
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.storage.CarPhoto
import app.otto.storage.CarPhotoFolder
import app.otto.voice.CallMemory
import app.otto.voice.Photo
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlinx.coroutines.Job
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

class GarageViewModel(
    private val saved: SavedGarage,
    private val watch: CarWatch,
    private val memory: CallMemory,
    private val carPhotos: CarPhotoFolder,
    private val drives: DriveBook,
) : ViewModel() {
    private val scanning = watch.scanning
    private var scanWork: Job? = null
    private val carNotForgotten = MutableStateFlow<Long?>(null)
    private val added = MutableStateFlow<CarId?>(null)
    private val logbookChange = MutableStateFlow<LogbookNotice?>(null)
    private var logbookChanges = 0L
    private var forgetsFailed = 0L
    private val photoEdits = MutableStateFlow(0L)
    private val photoTrouble = MutableStateFlow<CarPhotoNotice?>(null)
    private var photoTroubles = 0L

    val garage: StateFlow<Garage?> = saved.garage
    val scan: StateFlow<ScanState> = scanning.state
    val link: StateFlow<LinkState> = watch.state
    val held: StateFlow<NearbyAdapter?> = watch.held.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val garageProblems: StateFlow<List<GarageProblem>> = saved.problems
    val memoryNotForgotten: StateFlow<Long?> = carNotForgotten.asStateFlow()
    val carAdded: StateFlow<CarId?> = added.asStateFlow()
    val logbookNotice: StateFlow<LogbookNotice?> = logbookChange.asStateFlow()
    val photos: StateFlow<Map<CarId, CarPhoto>> = combine(saved.garage.map { it?.cars.orEmpty().map(SavedCar::id) }.distinctUntilChanged(), photoEdits) { cars, _ -> cars }
        .map { cars -> cars.mapNotNull { car -> carPhotos.photo(car)?.let { car to it } }.toMap() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val photoNotice: StateFlow<CarPhotoNotice?> = photoTrouble.asStateFlow()

    init {
        viewModelScope.launch { saved.load() }
    }

    fun addByHand(form: CarForm, units: Units) {
        val id = newCarId()
        viewModelScope.launch {
            saved.update { it.addByHand(id, form, units, Clock.System.now()) }
            added.value = id
        }
    }

    fun carAddedShown(car: CarId) {
        added.compareAndSet(car, null)
    }

    fun rename(id: CarId, name: String) = edit { it.rename(id, name) }

    fun logService(id: CarId, entry: ServiceEntry, fix: FixFor? = null) = changeLogbook(LogbookChange.Logged) { it.logService(id, entry, fix) }

    fun editService(id: CarId, at: Int, entry: ServiceEntry) = changeLogbook(LogbookChange.Edited) { it.editService(id, at, entry) }

    fun deleteService(id: CarId, at: Int) = changeLogbook(LogbookChange.Deleted) { it.deleteService(id, at) }

    fun setIntervals(id: CarId, intervals: Map<ServiceItem, ServiceInterval>) = changeLogbook(LogbookChange.IntervalsSaved) { it.setIntervals(id, intervals) }

    fun saveOdometer(id: CarId, miles: Miles) =
        changeLogbook(LogbookChange.OdometerSaved) { it.readOdometer(id, OdometerReading(miles, Clock.System.now(), OdometerSource.Told)) }

    fun logbookNoticeGone(shown: LogbookNotice) {
        logbookChange.compareAndSet(shown, null)
    }

    fun delete(id: CarId) {
        viewModelScope.launch {
            saved.update { it.delete(id) }
            if (!memory.forgetCar(id)) carNotForgotten.value = ++forgetsFailed
            photoAttempt(CarPhotoTrouble.NotRemoved) { carPhotos.remove(id) }
            drives.forget(id)
        }
    }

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

    fun memoryNoticeGone(shown: Long) {
        carNotForgotten.compareAndSet(shown, null)
    }

    fun select(id: CarId) = edit { it.select(id) }

    fun selectAnotherCar() = edit(Garage::selectAnotherCar)

    fun dismissGarageProblems() = saved.dismissProblems()

    fun search(target: CarId?) {
        scanWork?.cancel()
        scanWork = viewModelScope.launch { scanning.search(target) }
    }

    fun pick(adapter: NearbyAdapter) {
        val searching = scan.value as? ScanState.Searching ?: return
        scanWork?.cancel()
        scanWork = viewModelScope.launch { scanning.read(adapter, searching.target) }
    }

    fun use(adapter: NearbyAdapter) {
        scanWork?.cancel()
        viewModelScope.launch { watch.use(adapter) }
    }

    fun addScannedCar(name: String) {
        viewModelScope.launch { scanning.addCar(name) }
    }

    fun claimScannedCar(car: CarId) {
        viewModelScope.launch { scanning.claim(car) }
    }

    fun notMine(check: (ReadEnd.Looked) -> Unit) {
        viewModelScope.launch { scanning.notMine()?.let(check) }
    }

    fun dismissScan() {
        if (scan.value is ScanState.ReadingCar) return
        scanWork?.cancel()
        viewModelScope.launch { scanning.dismiss() }
    }

    fun disconnect() = watch.disconnect()

    fun liveBoard(units: Units): Flow<LiveBoard> = watch.liveBoard(units)

    fun showLive(shown: Boolean) = watch.showLive(shown)

    private fun editPhotos(edit: suspend () -> Unit) {
        viewModelScope.launch {
            edit()
            photoEdits.update { it + 1 }
        }
    }

    private fun changeLogbook(change: LogbookChange, edit: (Garage) -> Garage) {
        viewModelScope.launch {
            saved.update(edit)
            logbookChange.value = LogbookNotice(change, ++logbookChanges)
        }
    }

    private fun edit(change: (Garage) -> Garage) {
        viewModelScope.launch { saved.update(change) }
    }
}
