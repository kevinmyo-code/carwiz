package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.ByteLink
import app.otto.obd.Reading
import app.otto.obd.ScanOutcome
import app.otto.obd.scanCar
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.withTimeoutOrNull

enum class ScanProblem {
    NotAllowed,
    BluetoothOff,
    LocationOff,
    NoAdapterFound,
    CouldNotConnect,
    NotAnAdapter,
    AdapterSilent,
    NoCar,
    LinkLost,
}

sealed interface ScanState {
    data object Idle : ScanState
    data class Searching(val adapters: List<NearbyAdapter>, val target: CarId?) : ScanState
    data class ReadingCar(val adapter: NearbyAdapter, val target: CarId?) : ScanState
    data class Found(val car: CarId) : ScanState
    data class NewCar(val scan: Scan) : ScanState {
        val vin: Vin? get() = (scan.reads.vin as? Reading.Read)?.value
    }
    data class Failed(val problem: ScanProblem, val target: CarId?) : ScanState
}

class Scanning(
    private val radio: AdapterRadio,
    private val garage: SavedGarage,
    private val now: () -> Instant,
    private val newId: () -> CarId,
    private val scanCar: suspend (ByteLink) -> ScanOutcome = { it.scanCar() },
) {
    private val current = MutableStateFlow<ScanState>(ScanState.Idle)

    val state: StateFlow<ScanState> = current.asStateFlow()

    suspend fun search(target: CarId?) {
        when (radio.readiness()) {
            RadioReadiness.Off -> return fail(ScanProblem.BluetoothOff, target)
            RadioReadiness.NotAllowed -> return fail(ScanProblem.NotAllowed, target)
            RadioReadiness.LocationOff -> return fail(ScanProblem.LocationOff, target)
            RadioReadiness.Ready -> current.value = ScanState.Searching(emptyList(), target)
        }
        withTimeoutOrNull(SEARCH_TIME) {
            radio.sightings()
                .runningFold(emptyMap<String, NearbyAdapter>()) { seen, sighting ->
                    seen + (sighting.address to (sighting.takeIf { it.name != null } ?: seen[sighting.address] ?: sighting))
                }
                .collect { seen -> current.value = ScanState.Searching(ranked(seen.values), target) }
        }
        val searching = current.value
        if (searching is ScanState.Searching && searching.adapters.isEmpty()) fail(ScanProblem.NoAdapterFound, target)
    }

    suspend fun read(adapter: NearbyAdapter, target: CarId?) {
        current.value = ScanState.ReadingCar(adapter, target)
        val outcome = when (val connection = radio.connect(adapter, scanCar)) {
            is Connection.Failed -> return fail(connection.problem, target)
            is Connection.Open -> connection.value
        }
        when (outcome) {
            ScanOutcome.AdapterSilent -> fail(ScanProblem.AdapterSilent, target)
            ScanOutcome.NoCar -> fail(ScanProblem.NoCar, target)
            ScanOutcome.LinkLost -> fail(ScanProblem.LinkLost, target)
            is ScanOutcome.Scanned -> file(Scan(now(), outcome.scan), target)
        }
    }

    suspend fun addCar(name: String) {
        val offer = current.value as? ScanState.NewCar ?: return
        val id = newId()
        garage.update { it.add(id, name, offer.vin, listOf(offer.scan)) }
        current.value = ScanState.Found(id)
    }

    fun dismiss() {
        current.value = ScanState.Idle
    }

    private suspend fun file(scan: Scan, target: CarId?) {
        val received = garage.edit { garage ->
            when (val result = garage.receive(scan, target)) {
                is Received.Saved -> result.garage to result
                is Received.UnknownCar -> garage to result
            }
        }
        current.value = when (received) {
            is Received.Saved -> ScanState.Found(received.car)
            is Received.UnknownCar -> ScanState.NewCar(received.scan)
        }
    }

    private fun fail(problem: ScanProblem, target: CarId?) {
        current.value = ScanState.Failed(problem, target)
    }

    private fun ranked(adapters: Collection<NearbyAdapter>): List<NearbyAdapter> =
        adapters.sortedWith(compareByDescending<NearbyAdapter> { it.looksLikeAdapter() }.thenByDescending { it.name != null })

    private companion object {
        val SEARCH_TIME = 30.seconds
    }
}
