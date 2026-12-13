package app.otto.garage

import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Vin
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CallOdometerTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val moose = CarId("moose")
    private val civic = CarId("civic")
    private val odometerRanges = mapOf(
        "0120" to "412000000001",
        "0140" to "414000000001",
        "0160" to "416000000001",
        "0180" to "418000000001",
        "01A0" to "41A004000000",
    )
    private val car = healthyCar + odometerRanges + vinReply(corollaVin) + ("01A6" to "41A600000FB5")
    private val radio = FakeRadio().apply { replies = car }
    private val callUp = MutableStateFlow(false)
    private val garage = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private val lines = mutableListOf<String>()

    private fun TestScope.watch() = CarWatch(
        backgroundScope,
        radio,
        garage,
        SavedHold(MemoryFile()),
        foreground = MutableStateFlow(true),
        callUp = callUp,
        now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) },
        time = testScheduler.timeSource,
        newId = { CarId("new") },
        log = DebugLog { _, message -> lines += message },
    )

    private suspend fun TestScope.connectedWatch(): CarWatch {
        garage.update { it.add(civic, "Civic", civicVin).add(moose, "Moose", corollaVin) }
        return watch().also { it.scanning.read(obdLink, target = null) }
    }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private suspend fun fromCar(id: CarId = moose) = garage.load().car(id)?.odometers?.car

    @Test
    fun aCallWithAnAdapterReadsTheOdometerOnceAndSavesItOnTheCarWithItsVin() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(1, sent("01A6"))
        val calledAt = testScheduler.currentTime
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(2, sent("01A6"))
        assertEquals(OdometerReading(Miles(250), Instant.fromEpochMilliseconds(calledAt), OdometerSource.Car), fromCar())
        assertEquals(null, fromCar(civic))
    }

    @Test
    fun nothingIsReadWithoutACall() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(1, sent("01A6"))
    }

    @Test
    fun anAdapterMovedToAnotherCarSavesTheCallReadingOnTheCarItIsInNow() = runTest {
        val watch = connectedWatch()
        val mooseReading = fromCar()
        radio.replies = car + vinReply(civicVin) + ("01A6" to "41A600002710")
        radio.links.single().drop()
        while (radio.links.size < 2 || watch.state.value != LinkState.Connected(obdLink)) testScheduler.advanceTimeBy(100.milliseconds)
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(mooseReading, fromCar())
        assertEquals(Miles(621), fromCar(civic)?.miles)
        assertTrue(lines.none { civicVin.value in it || corollaVin.value in it }, "$lines")
    }

    @Test
    fun aCallReadingFromACarTheGarageDoesNotKnowIsNotSaved() = runTest {
        val watch = connectedWatch()
        radio.replies = car + vinReply(Vin.parse("WVWZZZ1KZAW000003")!!) + ("01A6" to "41A600002710")
        radio.links.single().drop()
        while (radio.links.size < 2 || watch.state.value != LinkState.Connected(obdLink)) testScheduler.advanceTimeBy(100.milliseconds)
        val before = garage.load()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(before.cars.map { it.odometers }, garage.load().cars.map { it.odometers })
    }

    @Test
    fun aCallReadingWithoutTheVinIsNotSaved() = runTest {
        connectedWatch()
        val before = fromCar()
        radio.links.single().replies = car + ("0902" to "NO DATA") + ("01A6" to "41A600002710")
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(before, fromCar())
        assertTrue(lines.any { "the VIN was not read" in it }, "$lines")
    }

    @Test
    fun aFailedReadIsNotAskedAgainInThatCall() = runTest {
        radio.replies = car + ("01A6" to "NO DATA")
        connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        listOf("0160", "0180", "01A0", "01A6").forEach { assertEquals(2, sent(it), "$it: once in the scan, once in the call") }
        assertEquals(null, fromCar())
    }

    @Test
    fun aCarWithoutTheOdometerIsAskedOnceACall() = runTest {
        radio.replies = car + ("01A0" to "41A000000000")
        connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(2, sent("01A0"))
        assertEquals(0, sent("01A6"))
        assertEquals(null, fromCar())
    }

    @Test
    fun eachCallReadsTheOdometerAgain() = runTest {
        connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.seconds)
        callUp.value = false
        runCurrent()
        callUp.value = true
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(3, sent("01A6"))
    }

    @Test
    fun aReadThatWorkedIsNotAskedAgainAfterAReconnectInTheSameCall() = runTest {
        val watch = connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(1.seconds)
        radio.links.single().drop()
        while (radio.links.size < 2 || watch.state.value != LinkState.Connected(obdLink)) testScheduler.advanceTimeBy(100.milliseconds)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(1, radio.links.last().sent.count { it == "01A6" }, "only the refresh scan after the reconnect reads it")
    }
}

private fun vinReply(vin: Vin): Pair<String, String> {
    val hex = vin.value.map { it.code.toString(16).uppercase().padStart(2, '0') }
    return "0902" to "014\r0:490201${hex.take(3).joinToString("")}\r1:${hex.subList(3, 10).joinToString("")}\r2:${hex.drop(10).joinToString("")}"
}
