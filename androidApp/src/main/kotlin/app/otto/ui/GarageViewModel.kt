package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.car.carSnapshot
import app.otto.garage.AdapterLink
import app.otto.garage.AdapterRadio
import app.otto.garage.CarId
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.GarageProblem
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedGarage
import app.otto.garage.ScanState
import app.otto.garage.Scanning
import app.otto.garage.keepFresh
import app.otto.model.Vin
import app.otto.voice.CarSnapshot
import app.otto.obd.DebugLog
import java.util.UUID
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GarageViewModel(private val saved: SavedGarage, radio: AdapterRadio, log: DebugLog) : ViewModel() {
    private val adapterLink = AdapterLink(radio, log)
    private val scanning = Scanning(
        radio,
        saved,
        now = Clock.System::now,
        newId = ::newCarId,
        read = adapterLink::scan,
        readOpenLink = adapterLink::scanOpenLink,
        log = log,
    )
    private var scanWork: Job? = null

    val garage: StateFlow<Garage?> = saved.garage
    val scan: StateFlow<ScanState> = scanning.state
    val link: StateFlow<LinkState> = adapterLink.state
    val garageProblems: StateFlow<List<GarageProblem>> = saved.problems
    val car: StateFlow<CarSnapshot> =
        saved.garage.map(::carSnapshot).stateIn(viewModelScope, SharingStarted.Eagerly, CarSnapshot.NoCar)

    init {
        viewModelScope.launch { saved.load() }
        viewModelScope.launch { adapterLink.run() }
        viewModelScope.launch { keepFresh(adapterLink.state, scanning::refresh) }
    }

    fun addCar(name: String, vin: Vin?) = edit { it.add(newCarId(), name, vin) }

    fun rename(id: CarId, name: String) = edit { it.rename(id, name) }

    fun delete(id: CarId) = edit { it.delete(id) }

    fun select(id: CarId) = edit { it.select(id) }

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

    fun addScannedCar(name: String) {
        viewModelScope.launch { scanning.addCar(name) }
    }

    fun dismissScan() {
        if (scan.value is ScanState.ReadingCar) return
        scanWork?.cancel()
        scanning.dismiss()
    }

    private fun edit(change: (Garage) -> Garage) {
        viewModelScope.launch { saved.update(change) }
    }

    private fun newCarId() = CarId(UUID.randomUUID().toString())
}
