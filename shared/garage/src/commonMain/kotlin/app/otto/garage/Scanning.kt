package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.AdapterProfile
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.obd.Reading
import app.otto.obd.ScanOutcome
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
    NewStandard,
    LinkLost,
}

sealed interface ScanState {
    data object Idle : ScanState
    data class Searching(val adapters: List<NearbyAdapter>, val target: CarId?) : ScanState
    data class ReadingCar(val adapter: NearbyAdapter, val target: CarId?) : ScanState
    data class Found(val car: CarId) : ScanState
    data class NewCar(val scan: Scan, val couldBe: List<SavedCar>) : ScanState {
        val vin: Vin? get() = (scan.reads.vin as? Reading.Read)?.value
    }
    data class Failed(val problem: ScanProblem, val target: CarId?) : ScanState
}

class Scanning(
    private val radio: AdapterRadio,
    private val garage: SavedGarage,
    private val now: () -> Instant,
    private val newId: () -> CarId,
    private val read: suspend (NearbyAdapter, AdapterProfile?) -> Connection<ScanOutcome>,
    private val readOpenLink: suspend (NearbyAdapter) -> Connection<ScanOutcome>,
    private val log: DebugLog = DebugLog.Off,
) {
    private val current = MutableStateFlow<ScanState>(ScanState.Idle)
    private var linkedCar: CarId? = null

    val state: StateFlow<ScanState> = current.asStateFlow()

    suspend fun search(target: CarId?) {
        val readiness = radio.readiness()
        log("search for ${target?.value}: radio $readiness")
        when (readiness) {
            RadioReadiness.Off -> return fail(ScanProblem.BluetoothOff, target)
            RadioReadiness.NotAllowed -> return fail(ScanProblem.NotAllowed, target)
            RadioReadiness.LocationOff -> return fail(ScanProblem.LocationOff, target)
            RadioReadiness.Ready -> current.value = ScanState.Searching(emptyList(), target)
        }
        withTimeoutOrNull(SEARCH_TIME) {
            radio.sightings()
                .runningFold(emptyMap<String, NearbyAdapter>()) { seen, sighting ->
                    val known = seen[sighting.address]
                    if (known == null || (known.name == null && sighting.name != null)) log("seen ${sighting.address} ${sighting.name}")
                    seen + (sighting.address to (sighting.takeIf { it.name != null } ?: known ?: sighting))
                }
                .collect { seen -> current.value = ScanState.Searching(ranked(seen.values), target) }
        }
        val searching = current.value
        if (searching is ScanState.Searching) log("search ended, found ${searching.adapters.size}")
        if (searching is ScanState.Searching && searching.adapters.isEmpty()) fail(ScanProblem.NoAdapterFound, target)
    }

    suspend fun read(adapter: NearbyAdapter, target: CarId?) {
        current.value = ScanState.ReadingCar(adapter, target)
        linkedCar = null
        log("connect ${adapter.address} ${adapter.name}")
        val known = garage.load().adapters[adapter.address]
        val outcome = when (val connection = read(adapter, known)) {
            is Connection.Failed -> return fail(connection.problem, target)
            is Connection.Open -> connection.value
        }
        when (outcome) {
            ScanOutcome.AdapterSilent -> fail(ScanProblem.AdapterSilent, target)
            is ScanOutcome.NoCar -> {
                garage.update { it.rememberAdapter(adapter.address, outcome.profile) }
                fail(ScanProblem.NoCar, target)
            }
            is ScanOutcome.NewStandard -> {
                garage.update { it.rememberAdapter(adapter.address, outcome.profile) }
                fail(ScanProblem.NewStandard, target)
            }
            ScanOutcome.LinkLost -> fail(ScanProblem.LinkLost, target)
            is ScanOutcome.Scanned -> file(Scan(now(), outcome.scan), target) { it.rememberAdapter(adapter.address, outcome.profile) }
        }
        log("scan ended: ${current.value}")
    }

    suspend fun addCar(name: String) {
        val offer = current.value as? ScanState.NewCar ?: return
        val id = newId()
        garage.update { it.add(id, name, offer.vin, listOf(offer.scan)) }
        log("added car ${id.value} with ${offer.vin}")
        linkedCar = id
        current.value = ScanState.Found(id)
    }

    suspend fun claim(car: CarId) {
        val offer = current.value as? ScanState.NewCar ?: return
        log("claimed by car ${car.value} with ${offer.vin}")
        file(offer.scan, car)
    }

    suspend fun refresh(adapter: NearbyAdapter) {
        when (val connection = readOpenLink(adapter)) {
            is Connection.Failed -> log("refresh failed: ${connection.problem}")
            is Connection.Open -> when (val outcome = connection.value) {
                is ScanOutcome.Scanned -> garage.update {
                    it.rememberAdapter(adapter.address, outcome.profile).refresh(Scan(now(), outcome.scan), linkedCar)
                }
                else -> log("refresh got $outcome")
            }
        }
    }

    fun dismiss() {
        current.value = ScanState.Idle
    }

    private suspend fun file(scan: Scan, target: CarId?, prepare: (Garage) -> Garage = { it }) {
        val received = garage.edit { before ->
            val garage = prepare(before)
            when (val result = garage.receive(scan, target)) {
                is Received.Saved -> result.garage to result
                is Received.UnknownCar -> garage to result
            }
        }
        if (received is Received.Saved) linkedCar = received.car
        current.value = when (received) {
            is Received.Saved -> ScanState.Found(received.car)
            is Received.UnknownCar -> ScanState.NewCar(received.scan, received.couldBe)
        }
    }

    private fun log(message: String) = log.write(LogTopic.Scan, message)

    private fun fail(problem: ScanProblem, target: CarId?) {
        log("failed: $problem")
        current.value = ScanState.Failed(problem, target)
    }

    private fun ranked(adapters: Collection<NearbyAdapter>): List<NearbyAdapter> =
        adapters.sortedWith(compareByDescending<NearbyAdapter> { it.looksLikeAdapter() }.thenByDescending { it.name != null })

    private companion object {
        val SEARCH_TIME = 30.seconds
    }
}
