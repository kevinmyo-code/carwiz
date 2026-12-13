package app.otto.garage

import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import kotlin.test.Test
import kotlin.test.assertEquals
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
    private val car = healthyCar + mapOf(
        "0120" to "412000000001",
        "0140" to "414000000001",
        "0160" to "416000000001",
        "0180" to "418000000001",
        "01A0" to "41A004000000",
        "01A6" to "41A600000FB5",
    )
    private val radio = FakeRadio().apply { replies = car }
    private val callUp = MutableStateFlow(false)
    private val garage = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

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
    )

    private suspend fun TestScope.connectedWatch(): CarWatch {
        garage.update { it.add(moose, "Moose") }
        return watch().also { it.scanning.read(obdLink, target = moose) }
    }

    private fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    private suspend fun fromCar() = garage.load().car(moose)?.odometers?.car

    @Test
    fun aCallWithAnAdapterReadsTheOdometerOnceAndSavesItOnTheCarTheLinkRead() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(1, sent("01A6"))
        val calledAt = testScheduler.currentTime
        callUp.value = true
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(2, sent("01A6"))
        assertEquals(OdometerReading(Miles(250), Instant.fromEpochMilliseconds(calledAt), OdometerSource.Car), fromCar())
    }

    @Test
    fun nothingIsReadWithoutACall() = runTest {
        connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(1, sent("01A6"))
    }

    @Test
    fun aFailedReadIsAskedAgainEveryTenSecondsUntilItWorks() = runTest {
        radio.replies = car + ("01A6" to "NO DATA")
        connectedWatch()
        callUp.value = true
        testScheduler.advanceTimeBy(5.seconds)
        assertEquals(2, sent("01A6"))
        assertEquals(null, fromCar())
        radio.links.single().replies = car
        testScheduler.advanceTimeBy(10.seconds)
        assertEquals(3, sent("01A6"))
        assertEquals(Miles(250), fromCar()?.miles)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(3, sent("01A6"))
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
