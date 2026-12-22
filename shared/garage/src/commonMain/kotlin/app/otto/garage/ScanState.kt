package app.otto.garage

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
    data class NewCar(val scan: Scan, val couldBe: List<SavedCar>) : ScanState {
        val vin: Vin? get() = scan.vin
    }
    data class Failed(val problem: ScanProblem, val target: CarId?) : ScanState
}
