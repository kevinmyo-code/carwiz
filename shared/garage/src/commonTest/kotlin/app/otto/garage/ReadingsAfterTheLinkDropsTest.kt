package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.LivePid
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingsAfterTheLinkDropsTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val truck = CarId("truck")
    private val wagon = CarId("wagon")
    private val truckAnswers = healthyCar + vinReply(civicVin) + mapOf("0100" to "4100BFBFA813", "0105" to "41059C") + mapOf("020000" to "42000058180000", "020200" to "4202000420", "020500" to "4205007A")
    private val radio = FakeRadio().apply { replies = truckAnswers }
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private suspend fun TestScope.aCallWithTheDongleInTheTruck(picked: CarId): CarWatch {
        saved.update { it.add(wagon, "Wagon").add(truck, "Truck", civicVin) }
        val watch = carWatch(radio, saved, callUp = MutableStateFlow(true))
        assertIs<ReadEnd.Filed>(watch.scanning.read(dongle, target = truck))
        saved.update { it.select(picked) }
        advanceTimeBy(1.minutes)
        assertEquals(true, watch.hasTheTrucksReadings())
        return watch
    }

    private fun TestScope.theLinkDropsForGood() {
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        advanceTimeBy(5.seconds)
    }

    private suspend fun CarWatch.hasTheTrucksReadings(): Boolean {
        val coolant = live.value.samples[LivePid.CoolantTemperature].orEmpty().any { it.reading == Reading.Read(116.0) }
        val frame = (reads.freezeFrame(1.seconds) as? CallRead.Done)?.reading is Reading.Read
        assertEquals(coolant, frame, "the live values and the freeze frame are kept or dropped together")
        return coolant
    }

    @Test
    fun theReadingsOfThePickedCarAreKept() = runTest {
        val watch = aCallWithTheDongleInTheTruck(picked = truck)
        theLinkDropsForGood()
        assertEquals(true, watch.hasTheTrucksReadings())
    }

    @Test
    fun theReadingsOfTheFirstCarAreKeptWhileTheGarageHasNoCar() = runTest {
        val watch = carWatch(radio, saved, callUp = MutableStateFlow(true))
        assertIs<ReadEnd.Unfiled>(watch.scanning.read(dongle, target = null))
        advanceTimeBy(1.minutes)
        theLinkDropsForGood()
        assertEquals(true, watch.hasTheTrucksReadings())
    }

    @Test
    fun theReadingsOfAnotherCarAreDropped() = runTest {
        val watch = aCallWithTheDongleInTheTruck(picked = wagon)
        theLinkDropsForGood()
        assertEquals(false, watch.hasTheTrucksReadings())
    }

    @Test
    fun pickingAnotherCarDropsTheReadingsOfTheCarThatWasPicked() = runTest {
        val watch = aCallWithTheDongleInTheTruck(picked = truck)
        theLinkDropsForGood()
        saved.update { it.select(wagon) }
        runCurrent()
        assertEquals(false, watch.hasTheTrucksReadings())
    }
}
