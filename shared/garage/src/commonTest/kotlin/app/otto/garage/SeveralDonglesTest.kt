package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SeveralDonglesTest {
    private suspend fun TestScope.bothDonglesKnown(garage: DongleGarage): CarWatch {
        garage.plug(dongle, carWithoutVin)
        garage.plug(otherDongle, truckAnswers + moving)
        val watch = garage.watch()
        watch.scanning.read(otherDongle, truck)
        watch.scanning.read(dongle, moose)
        advanceTimeBy(10.seconds)
        return watch
    }

    private fun TestScope.truckAndMoose() = DongleGarage(this) { add(truck, "Truck", civicVin).add(moose, "Moose") }

    @Test
    fun theDongleOfTheCarTheUserDrivesTakesOverFromOneOutOfReach() = runTest {
        val garage = truckAndMoose()
        val watch = bothDonglesKnown(garage)
        garage.radio.unplug(dongle)
        advanceTimeBy(10.minutes)
        assertEquals(LinkState.Connected(otherDongle), watch.state.value)
        assertEquals(truck, watch.carOnAdapter()?.id)
        assertTrue(garage.drives(truck).isNotEmpty())
    }

    @Test
    fun aDongleTheUserDisconnectedDoesNotTakeOver() = runTest {
        val garage = truckAndMoose()
        garage.plug(dongle, carWithoutVin)
        garage.plug(otherDongle, truckAnswers)
        val watch = garage.watch()
        watch.scanning.read(otherDongle, truck)
        advanceTimeBy(10.seconds)
        watch.disconnect()
        watch.scanning.read(dongle, moose)
        advanceTimeBy(10.seconds)
        garage.radio.unplug(dongle)
        advanceTimeBy(10.minutes)
        assertEquals(dongle, watch.state.value.heldAdapter)
    }

    @Test
    fun aKnownDongleThatPowersUpWakesASleepingLink() = runTest {
        val garage = truckAndMoose()
        val watch = bothDonglesKnown(garage)
        garage.radio.unplug(otherDongle)
        garage.radio.unplug(dongle)
        advanceTimeBy(30.minutes)
        assertEquals(LinkState.Asleep(dongle), watch.state.value)
        assertEquals(listOf(dongle, otherDongle), watch.adaptersToReach.first())
        garage.plug(otherDongle, truckAnswers)
        watch.adapterNearby(otherDongle.address)
        advanceTimeBy(10.seconds)
        assertEquals(LinkState.Connected(otherDongle), watch.state.value)
    }

    @Test
    fun aKnownDongleNearbyDoesNotEndAnOpenLink() = runTest {
        val garage = truckAndMoose()
        val watch = bothDonglesKnown(garage)
        watch.adapterNearby(otherDongle.address)
        advanceTimeBy(1.minutes)
        assertEquals(LinkState.Connected(dongle), watch.state.value)
        assertEquals(listOf(dongle), watch.adaptersToReach.first())
        assertEquals(listOf(dongle, otherDongle), watch.adaptersKept.first())
    }

    @Test
    fun aCallFindsADongleItHasNeverSeenWhenTheHeldOneIsOutOfReach() = runTest {
        val garage = truckAndMoose()
        garage.plug(dongle, carWithoutVin)
        val watch = garage.watch()
        watch.scanning.read(dongle, moose)
        garage.radio.unplug(dongle)
        garage.plug(otherDongle, truckAnswers)
        garage.radio.seen = listOf(otherDongle)
        advanceTimeBy(1.minutes)
        assertEquals(truck, assertIs<GuidedStep.FirstRead>(watch.guided.connect(40.seconds)).car)
        assertEquals(otherDongle, watch.state.value.heldAdapter)
    }

    @Test
    fun aNewDongleInACarWithoutAVinTellsNothingAboutTheCarOfTheFirstDongle() = runTest {
        val garage = DongleGarage(this) { add(s13, "S13").add(moose, "Moose").add(truck, "Truck", civicVin) }
        garage.plug(dongle, carWithoutVin)
        garage.plug(otherDongle, carWithoutVin + ("03" to "43010500"))
        val watch = garage.watch()
        watch.scanning.read(dongle, moose)
        garage.pick(truck)
        watch.use(otherDongle)
        advanceTimeBy(12.minutes)
        assertEquals(setOf("P0133"), garage.codes(moose))
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
    }

    @Test
    fun aCallAsksWhenTheOnlyDongleItSeesReadsACarWithoutAVin() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(truck, "Truck", civicVin) }
        garage.plug(dongle, carWithoutVin)
        garage.radio.seen = listOf(dongle)
        val watch = garage.watch()
        assertIs<GuidedStep.NeedsName>(watch.guided.connect(40.seconds))
        assertEquals(emptySet(), garage.codes(truck))
    }

    @Test
    fun aCallPrefersTheDongleLastReadInThePickedCar() = runTest {
        val garage = truckAndMoose()
        garage.holdFile.write("""{"address":"00:33","others":[{"address":"00:11","car":"moose"},{"address":"00:22","car":"truck"}]}""")
        garage.plug(dongle, carWithoutVin)
        garage.plug(otherDongle, truckAnswers)
        garage.radio.seen = listOf(dongle, otherDongle)
        val watch = garage.watch()
        garage.pick(truck)
        assertEquals(truck, assertIs<GuidedStep.FirstRead>(watch.guided.connect(60.seconds)).car)
        assertEquals(setOf("P0420"), garage.codes(truck))
        assertEquals(emptySet(), garage.codes(moose))
    }
}
