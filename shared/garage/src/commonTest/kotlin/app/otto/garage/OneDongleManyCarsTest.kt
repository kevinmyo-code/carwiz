package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OneDongleManyCarsTest {
    private val added = CarId("new")

    @Test
    fun aCarWithoutAVinIsAskedAboutWhileACarThatGivesItsVinIsPicked() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(truck, "Truck", civicVin) }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        garage.move(dongle, carWithoutVin + moving, wait = 12.minutes)
        val offer = assertIs<ScanState.NewCar>(watch.scanning.state.value)
        assertNull(offer.vin)
        assertEquals(moose, offer.likely?.id)
        assertNull(watch.carOnAdapter())
        assertIs<AdapterPlace.UnknownCar>(watch.adapterPlace())
        watch.scanning.claim(moose)
        advanceTimeBy(6.minutes)
        assertEquals(setOf("P0133"), garage.codes(moose))
        assertEquals(setOf("P0420"), garage.codes(truck))
    }

    @Test
    fun theSameCarWithoutAVinIsAskedAboutOnlyOnceOnALink() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(truck, "Truck", civicVin) }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        garage.move(dongle, carWithoutVin, wait = 12.minutes)
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
        watch.scanning.dismiss()
        advanceTimeBy(20.minutes)
        assertEquals(ScanState.Idle, watch.scanning.state.value)
    }

    @Test
    fun aSecondCarWithoutAVinTakesThePlaceOfTheFirstOnesQuestion() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(s13, "S13").add(truck, "Truck", civicVin) }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        garage.move(dongle, carWithoutVin, wait = 12.minutes)
        assertNull(assertIs<ScanState.NewCar>(watch.scanning.state.value).vin)
        garage.move(dongle, carWithoutVin + ("03" to "43010500"), wait = 12.minutes)
        watch.scanning.claim(s13)
        assertEquals(setOf("P0500"), garage.codes(s13))
        assertEquals(emptySet(), garage.codes(moose))
    }

    @Test
    fun aNewCarNamedAfterTheDongleLeftItKeepsTheNextCarsReads() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(1.minutes)
        garage.move(dongle, carWithoutVin + moving)
        watch.scanning.addCar("Truck")
        garage.pick(moose)
        advanceTimeBy(12.minutes)
        assertEquals(setOf("P0420"), garage.codes(added))
        assertEquals(setOf("P0133"), garage.codes(moose))
        assertTrue(garage.drives(added).single().ended < garage.drives(moose).single().started)
    }

    @Test
    fun aNewCarClaimedAfterTheDongleLeftItKeepsTheNextCarsReads() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(s13, "Truck by hand") }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(1.minutes)
        garage.pick(moose)
        garage.move(dongle, carWithoutVin)
        watch.scanning.claim(s13)
        garage.pick(moose)
        advanceTimeBy(12.minutes)
        assertEquals(setOf("P0420"), garage.codes(s13))
    }

    @Test
    fun aSecondNewCarTakesThePlaceOfAnUnansweredOffer() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(1.minutes)
        assertEquals(civicVin, assertIs<ScanState.NewCar>(watch.scanning.state.value).vin)
        garage.move(dongle, vanAnswers, wait = 6.minutes)
        assertEquals(corollaVin, assertIs<ScanState.NewCar>(watch.scanning.state.value).vin)
    }

    @Test
    fun aCallReadsTheCarTheDongleIsInAndNotTheUnansweredOffer() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(1.minutes)
        garage.move(dongle, carWithoutVin, wait = 10.seconds)
        val step = assertIs<GuidedStep.FirstRead>(watch.guided.connect(20.seconds))
        assertEquals(listOf("P0133"), step.codes.map { it.code.value })
    }

    @Test
    fun anotherCarAddedByHandTakesNoReadsOfTheCarOnTheLink() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        garage.plug(dongle, carWithoutVin)
        val watch = garage.watch()
        watch.scanning.read(dongle, moose)
        garage.saved.update { it.add(s13, "S13") }
        advanceTimeBy(12.minutes)
        assertEquals(emptySet(), garage.codes(s13))
        assertEquals(moose, watch.carOnAdapter()?.id)
        assertEquals(moose, assertIs<AdapterPlace.GarageCar>(watch.adapterPlace()).car.id)
    }

    @Test
    fun aQuickSwapComparesNoFuelTrimsOfTwoCars() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(truck, "Truck", civicVin) }
        garage.plug(dongle, truckAnswers + moving)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        advanceTimeBy(10.minutes)
        garage.pick(moose)
        garage.move(dongle, carWithoutVin + moving + ("0107" to "410798"), wait = 8.minutes)
        assertEquals(emptyList(), garage.alerts)
        assertTrue(garage.drives(moose).isNotEmpty())
    }

    @Test
    fun aQuickSwapToACarWithAnUnclearVinRaisesNoFalseAlert() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(truck, "Truck", civicVin) }
        garage.plug(dongle, truckAnswers + moving)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        advanceTimeBy(10.minutes)
        garage.pick(moose)
        garage.move(dongle, carWithoutVin + moving + ("0107" to "410798") + ("0902" to "UNABLE TO CONNECT"), wait = 4.minutes)
        assertEquals(emptyList(), garage.alerts)
    }

    @Test
    fun liveValuesOfACarWhoseKeyIsOffAtFirstStayOutOfTheLastCarsDrive() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose").add(truck, "Truck", civicVin) }
        garage.plug(dongle, truckAnswers + moving)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        advanceTimeBy(10.minutes)
        garage.pick(moose)
        garage.move(dongle, keyOff, wait = 7.seconds)
        garage.radio.at(dongle).links.last().replies = carWithoutVin + moving + ("0105" to "4105A0")
        advanceTimeBy(8.minutes)
        assertEquals(listOf<DriveAlert>(DriveAlert.Overheating(120.0)), garage.alerts)
        assertEquals(setOf(95.0), garage.drives(truck).flatMap { it.readings[LivePid.CoolantTemperature].orEmpty() }.map { it.value }.toSet())
    }

    @Test
    fun anUnansweredNewCarIsStillAskedAboutAfterACallWithTheDongleUnplugged() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(1.minutes)
        garage.radio.unplug(dongle)
        advanceTimeBy(20.seconds)
        assertIs<GuidedStep.NeedsName>(watch.guided.connect(20.seconds))
        assertEquals(civicVin, assertIs<ScanState.NewCar>(watch.scanning.state.value).vin)
    }

    @Test
    fun aQuestionAboutACarWithoutAVinIsWithdrawnOnceItsVinIsRead() = runTest {
        val garage = DongleGarage(this) { add(truck, "Truck", civicVin) }
        garage.plug(dongle, truckAnswers)
        val watch = garage.watch()
        watch.scanning.read(dongle, truck)
        garage.move(dongle, truckAnswers + ("0902" to "NO DATA"), wait = 6.minutes)
        assertIs<ScanState.NewCar>(watch.scanning.state.value)
        garage.radio.at(dongle).links.last().let { it.replies = it.replies + vinReply(civicVin) }
        advanceTimeBy(12.minutes)
        assertEquals(ScanState.Idle, watch.scanning.state.value)
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
    }

    @Test
    fun codesFiledBeforeAMissedVinAnsweredMoveToTheCarThatGaveIt() = runTest {
        val garage = DongleGarage(this) { add(truck, "Truck", civicVin).add(moose, "Moose") }
        garage.plug(dongle, carWithoutVin)
        val watch = garage.watch()
        watch.scanning.read(dongle, moose)
        garage.move(dongle, truckAnswers + ("0902" to "NO DATA"))
        assertEquals(setOf("P0133", "P0420"), garage.codes(moose))
        garage.radio.at(dongle).links.last().let { it.replies = it.replies + vinReply(civicVin) }
        advanceTimeBy(12.minutes)
        assertEquals(setOf("P0133"), garage.codes(moose))
        assertEquals(setOf("P0420"), garage.codes(truck))
    }

    @Test
    fun aScanOnThePageOfAnOldCarWithATypedVinIsSavedThere() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose", corollaVin) }
        garage.plug(dongle, carWithoutVin)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(1.minutes)
        assertEquals(ScanNow.Filed(moose), watch.scanNow(moose))
        advanceTimeBy(6.minutes)
        assertEquals(setOf("P0133"), garage.codes(moose))
        assertEquals(AdapterPlace.PickedCar, watch.adapterPlace())
    }

    @Test
    fun anOldCarWithATypedVinSavesByItself() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose", corollaVin).tell(moose, CarDetails.None.copy(year = 1998)) }
        garage.plug(dongle, carWithoutVin)
        val watch = garage.watch()
        watch.use(dongle)
        advanceTimeBy(6.minutes)
        assertEquals(setOf("P0133"), garage.codes(moose))
    }
}
