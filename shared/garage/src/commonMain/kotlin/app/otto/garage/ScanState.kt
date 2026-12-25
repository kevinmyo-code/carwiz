package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin

enum class ScanProblem {
    NotAllowed,
    BluetoothOff,
    LocationOff,
    NoAdapterFound,
    CouldNotConnect,
    NotAnAdapter,
    AdapterSilent,
    NoCar,
    NewStandard,
    LinkLost,
    Paused,
}

sealed interface ScanState {
    data object Idle : ScanState
    data class Searching(val adapters: List<NearbyAdapter>, val target: CarId?) : ScanState
    data class Seen(val adapters: List<NearbyAdapter>, val target: CarId?) : ScanState
    data class ReadingCar(val adapter: NearbyAdapter, val target: CarId?) : ScanState
    data class Found(val car: CarId) : ScanState
    data class NewCar(val scan: Scan, val couldBe: List<SavedCar>, val read: CarDetails? = null, val likely: SavedCar? = null, val clashes: SavedCar? = null, val visit: Int = 0) : ScanState {
        val vin: Vin? get() = scan.vin
        val readAs: String? get() = read?.let(::nameFor)
        val mainChoice: SavedCar? get() = likely ?: vin.let { read -> if (read == null) couldBe.singleOrNull() else couldBe.firstOrNull { it.hasMistyped(read) } }
        val addIsMain: Boolean get() = mainChoice == null && (vin != null || couldBe.isEmpty())
        val mayBeSaved: Boolean get() = couldBe.any { it.id != clashes?.id }
    }
    data class Failed(val problem: ScanProblem, val target: CarId?) : ScanState
}
