package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class NewCarReadsWaitTest {
    private val added = CarId("new")

    private suspend fun DongleGarage.scannedInMoose(): CarWatch {
        plug(dongle, carWithoutVin)
        return watch().also { it.scanning.read(dongle, moose) }
    }

    private suspend fun DongleGarage.kept(car: CarId) = "${codes(car)} ${drives(car).size} drives"

    private fun DongleGarage.unplug(test: TestScope, away: Duration = 20.minutes) {
        radio.unplug(dongle)
        test.advanceTimeBy(away)
    }

    private fun TestScope.drivesTheNewCar(garage: DongleGarage, drives: Duration = 20.minutes) {
        garage.move(dongle, truckAnswers + moving + ("0902" to "NO DATA"), wait = 1.minutes)
        garage.radio.at(dongle).links.last().let { it.replies += vinReply(civicVin) }
        advanceTimeBy(drives)
    }

    private suspend fun TestScope.newCarMissedItsVinOnce(garage: DongleGarage = DongleGarage(this) { add(moose, "Moose") }): Pair<DongleGarage, CarWatch> {
        val watch = garage.scannedInMoose()
        drivesTheNewCar(garage)
        assertEquals(civicVin, assertIs<ScanState.NewCar>(watch.scanning.state.value).vin)
        return garage to watch
    }

    @Test
    fun whileTheQuestionWaitsNothingIsOnThePickedCar() = runTest {
        val (garage) = newCarMissedItsVinOnce()
        assertEquals("[P0133] 0 drives", garage.kept(moose))
    }

    @Test
    fun theCodesLeaveThePickedCarAsSoonAsTheVinIsRead() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        garage.scannedInMoose()
        garage.move(dongle, truckAnswers + moving + ("0902" to "NO DATA"), wait = 1.minutes)
        assertEquals("[P0133, P0420]", garage.codes(moose).toString())
        garage.radio.at(dongle).links.last().let { it.replies += vinReply(civicVin) }
        advanceTimeBy(1.minutes)
        garage.unplug(this)
        assertEquals("[P0133] 0 drives", garage.kept(moose))
    }

    @Test
    fun aCarAddedWhileStillConnectedTakesItsCodesAndItsWholeDrive() = runTest {
        val (garage, watch) = newCarMissedItsVinOnce()
        watch.scanning.addCar("Truck")
        advanceTimeBy(10.minutes)
        assertEquals("[P0133] 0 drives", garage.kept(moose))
        assertEquals("[P0420] 1 drives", garage.kept(added))
        assertTrue(garage.drives(added).single().let { it.ended - it.started } >= 28.minutes)
    }

    @Test
    fun aCarAddedAfterParkingAndUnpluggingTakesItsCodesAndItsWholeDrive() = runTest {
        val (garage, watch) = newCarMissedItsVinOnce()
        garage.unplug(this)
        watch.scanning.addCar("Truck")
        advanceTimeBy(1.minutes)
        assertEquals("[P0133] 0 drives", garage.kept(moose))
        assertEquals("[P0420] 1 drives", garage.kept(added))
        assertTrue(garage.drives(added).single().let { it.ended - it.started } >= 20.minutes)
        assertEquals(setOf(civicVin), garage.saved.load().car(added)!!.scans.map { it.vin }.toSet())
    }

    @Test
    fun aCarAddedRightAfterUnpluggingTakesTheEndOfItsDriveToo() = runTest {
        val (garage, watch) = newCarMissedItsVinOnce()
        garage.unplug(this, away = 1.minutes)
        watch.scanning.addCar("Truck")
        advanceTimeBy(20.minutes)
        assertEquals("[P0133] 0 drives", garage.kept(moose))
        assertTrue(garage.drives(added).single().let { it.ended - it.started } >= 20.minutes)
    }

    @Test
    fun anAnswerThatNamesACarOfTheGarageFilesThemThere() = runTest {
        val (garage, watch) = newCarMissedItsVinOnce(DongleGarage(this) { add(truck, "Truck").add(moose, "Moose") })
        garage.move(dongle, carWithoutVin + moving, wait = 20.minutes)
        watch.scanning.claim(truck)
        advanceTimeBy(1.minutes)
        assertEquals("[P0420] 1 drives", garage.kept(truck))
        assertEquals("[P0133] 1 drives", garage.kept(moose))
        assertEquals(null, garage.saved.load().car(moose)!!.vin)
    }

    @Test
    fun aDriveOfThePickedCarRightBeforeTheMoveStaysOnIt() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        garage.plug(dongle, carWithoutVin + moving)
        val watch = garage.watch()
        watch.scanning.read(dongle, moose)
        advanceTimeBy(10.minutes)
        drivesTheNewCar(garage)
        garage.unplug(this)
        watch.scanning.addCar("Truck")
        advanceTimeBy(1.minutes)
        val own = garage.drives(moose).single()
        val new = garage.drives(added).single()
        assertTrue(own.ended - own.started in 9.minutes..10.minutes, "$own")
        assertTrue(new.started >= own.ended && new.ended - new.started >= 20.minutes, "$new")
        assertEquals(emptyList(), new.codesSet)
    }

    @Test
    fun theDriveOfANewCarThatGaveItsVinAtOnceWaitsToo() = runTest {
        val garage = DongleGarage(this) { add(moose, "Moose") }
        val watch = garage.scannedInMoose()
        garage.move(dongle, truckAnswers + moving, wait = 20.minutes)
        garage.unplug(this)
        assertEquals("[P0133] 0 drives", garage.kept(moose))
        watch.scanning.addCar("Truck")
        advanceTimeBy(1.minutes)
        assertEquals("[P0420] 1 drives", garage.kept(added))
    }

    @Test
    fun aCarThatIsNotTheUsersLeavesNothingBehind() = runTest {
        val (garage, watch) = newCarMissedItsVinOnce()
        garage.unplug(this)
        watch.scanning.notMine()
        garage.saved.update { it.returnToOwnCar().add(added, "Truck", civicVin) }
        advanceTimeBy(1.minutes)
        assertEquals("[P0133] 0 drives", garage.kept(moose))
        assertEquals("[] 0 drives", garage.kept(added))
    }

    @Test
    fun theMilesOfTheDriveLeaveThePickedCar() = runTest {
        val told = OdometerReading(Miles(150_000), Instant.fromEpochMilliseconds(0) - 1.hours, OdometerSource.Told)
        val garage = DongleGarage(this) { add(moose, "Moose").readOdometer(moose, told) }
        garage.scannedInMoose()
        garage.move(dongle, truckAnswers + moving + ("0902" to "NO DATA"), wait = 3.minutes)
        assertEquals(OdometerSource.Estimated, garage.saved.load().car(moose)!!.odometers.current?.source)
        garage.radio.at(dongle).links.last().let { it.replies += vinReply(civicVin) }
        advanceTimeBy(20.minutes)
        assertEquals(told, garage.saved.load().car(moose)!!.odometers.current)
    }
}
