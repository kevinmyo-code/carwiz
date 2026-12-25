package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.ByteLink
import app.otto.obd.Reading
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy

internal val truck = CarId("truck")
internal val moose = CarId("moose")
internal val s13 = CarId("s13")
internal val dongle = NearbyAdapter("00:11", "OBDII")
internal val otherDongle = NearbyAdapter("00:22", "OBDII")

internal val moving = "010D" to "410D3C"
internal val carWithoutVin = healthyCar + mapOf(
    "0100" to "4100BFBFA813",
    "0902" to "NO DATA",
    "03" to "43010133",
    "0105" to "410587",
    "010D" to "410D00",
    "0106" to "410680",
    "0107" to "410780",
)
internal val keyOff = healthyCar + listOf("0100", "0902", "03", "07", "0A", "0101", "0105", "010D").associateWith { "UNABLE TO CONNECT" }
internal val truckAnswers = carWithoutVin + vinReply(civicVin) + ("03" to "43010420")
internal val vanAnswers = carWithoutVin + vinReply(corollaVin) + ("03" to "43010301")

internal class DongleRadio : AdapterRadio {
    private val plugged = mutableMapOf<String, FakeRadio>()
    var seen: List<NearbyAdapter> = emptyList()

    fun at(adapter: NearbyAdapter): FakeRadio = plugged.getOrPut(adapter.address) { FakeRadio() }

    fun unplug(adapter: NearbyAdapter) = plugged.remove(adapter.address)?.links?.lastOrNull()?.drop()

    override fun readiness() = RadioReadiness.Ready

    override fun sightings() = flow {
        seen.forEach { emit(it) }
        awaitCancellation()
    }

    override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> =
        plugged[adapter.address]?.connect(adapter, use) ?: Connection.Failed(ScanProblem.CouldNotConnect)
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class DongleGarage(private val test: TestScope, cars: Garage.() -> Garage) {
    val radio = DongleRadio()
    val holdFile = MemoryFile()
    private val driveFiles = MemoryDriveFiles()
    val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    val alerts = mutableListOf<DriveAlert>()
    private val startWith = cars

    suspend fun watch(): CarWatch {
        saved.update { it.startWith() }
        return test.carWatch(radio, saved, driveFiles = driveFiles, holdFile = holdFile).also { watch ->
            test.backgroundScope.launch { watch.alerts.collect { alerts += it } }
        }
    }

    fun plug(adapter: NearbyAdapter, car: Map<String, String>) {
        radio.at(adapter).replies = car
    }

    fun move(adapter: NearbyAdapter, car: Map<String, String>, wait: Duration = 1.minutes) {
        plug(adapter, car)
        radio.at(adapter).links.last().drop()
        test.advanceTimeBy(wait)
    }

    suspend fun pick(car: CarId) = saved.update { it.select(car) }

    suspend fun codes(car: CarId): Set<String> =
        saved.load().car(car)!!.scans.flatMap { (it.reads.stored as? Reading.Read)?.value.orEmpty() }.map { it.value }.toSet()

    suspend fun drives(car: CarId) = DriveBook(driveFiles).drives(car, Instant.DISTANT_PAST, Instant.DISTANT_FUTURE).drives
}
