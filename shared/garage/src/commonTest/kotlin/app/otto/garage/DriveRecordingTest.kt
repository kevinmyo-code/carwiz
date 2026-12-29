package app.otto.garage

import app.otto.model.CarId
import app.otto.model.EstimateBasis
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.obd.SinceClearedAsk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class DriveRecordingTest : WatchedDriveTest() {
    private val civic = CarId("civic")
    override val wallClock: Instant = Instant.parse("2026-12-17T08:00:00Z")
    private val book = DriveBook(driveFiles)
    private val voltageSupported = arrayOf("0120" to "412000000001", "0140" to "414040000000", "0142" to "41423700")

    private suspend fun TestScope.drivingTheCivic(): CarWatch {
        garage.update { it.add(civic, "Civic") }
        val watch = watch()
        watch.scanning.read(obdLink, target = civic)
        runCurrent()
        return watch
    }

    private suspend fun drives() = book.drives(civic, Instant.DISTANT_PAST, Instant.DISTANT_FUTURE).drives

    @Test
    fun aDriveOfAGarageCarKeepsItsReadingsAndTheCodeSetOnTheWay() = runTest {
        carSays(movingAt60, *voltageSupported)
        val watch = drivingTheCivic()
        testScheduler.advanceTimeBy(3.minutes)
        carSays(misfireStored)
        testScheduler.advanceTimeBy(2.minutes)
        watch.disconnect()
        runCurrent()
        val drive = drives().single()
        assertEquals(setOf(LivePid.CoolantTemperature, LivePid.VehicleSpeed, LivePid.ControlModuleVoltage), drive.readings.keys)
        assertEquals(listOf(95.0), drive.readings.getValue(LivePid.CoolantTemperature).map { it.value }.distinct())
        assertEquals(listOf(14.08), drive.readings.getValue(LivePid.ControlModuleVoltage).map { it.value }.distinct())
        assertTrue(drive.readings.getValue(LivePid.VehicleSpeed).size >= 29)
        val set = drive.codesSet.single()
        assertEquals(DtcCode.parse("P0301"), set.code)
        assertTrue(set.at - drive.started in 3.minutes..4.minutes, "set ${set.at - drive.started} in")
    }

    @Test
    fun aCodeTheCarHadWhenTheDriveBeganIsNotACodeSet() = runTest {
        carSays(misfireStored)
        val watch = drivingTheCivic()
        testScheduler.advanceTimeBy(3.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(emptyList(), drives().single().codesSet)
    }

    @Test
    fun aLongDriveIsSavedEveryTwoMinutesIntoOneFile() = runTest {
        drivingTheCivic()
        testScheduler.advanceTimeBy(2.minutes + 5.seconds)
        assertEquals(1, driveFiles.texts.size)
        val firstSave = driveFiles.writes
        testScheduler.advanceTimeBy(4.minutes)
        assertEquals(1, driveFiles.texts.size)
        assertTrue(driveFiles.writes > firstSave)
        assertTrue(drives().single().ended - drives().single().started >= 6.minutes)
    }

    @Test
    fun aDriveEndsAfterTheCarGoesQuietAndKeepsItsLastAnswerAsTheEnd() = runTest {
        drivingTheCivic()
        testScheduler.advanceTimeBy(3.minutes)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(10.minutes)
        val drive = drives().single()
        assertTrue(drive.ended - drive.started in (3.minutes - 20.seconds)..3.minutes, "ended ${drive.ended - drive.started} in")
    }

    @Test
    fun aVinThatReadsLateKeepsTheDriveInOnePiece() = runTest {
        garage.update { it.add(civic, "Civic", civicVin) }
        carSays(movingAt60)
        watch().use(obdLink)
        testScheduler.advanceTimeBy(90.seconds)
        carSays(vinReply(civicVin))
        testScheduler.advanceTimeBy(5.minutes)
        val drive = drives().single()
        assertTrue(drive.ended - drive.started >= 6.minutes, "lasted ${drive.ended - drive.started}")
    }

    @Test
    fun aGuestCarRecordsNothing() = runTest {
        garage.update { it.add(civic, "Civic") }
        val watch = watch()
        watch.scanning.read(obdLink, ScanUse.Guest(SinceClearedAsk.Skip))
        testScheduler.advanceTimeBy(5.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(emptyMap(), driveFiles.texts)
    }

    @Test
    fun aCarNotInTheGarageRecordsNothing() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(5.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(emptyMap(), driveFiles.texts)
    }

    @Test
    fun aDeletedCarsDriveStopsBeingSaved() = runTest {
        drivingTheCivic()
        testScheduler.advanceTimeBy(1.minutes)
        garage.update { it.delete(civic) }
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals(emptyMap(), driveFiles.texts)
    }

    @Test
    fun aNewDriveKeepsTheOldOnes() = runTest {
        book.save(RecordedDrive(civic, wallClock - 800.days, wallClock - 800.days + 20.minutes, mapOf(LivePid.VehicleSpeed to listOf(DriveSample(0, 30.0))), emptyList()))
        drivingTheCivic()
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals(wallClock - 800.days, book.startTimes(civic).first())
        assertEquals(2, book.startTimes(civic).size)
    }

    private suspend fun mileage() = garage.load().car(civic)?.odometers

    private suspend fun tellTheMileage(at: Instant) =
        garage.update { it.readOdometer(civic, OdometerReading(Miles(200_000), at, OdometerSource.Told)) }

    @Test
    fun aDriveMovesTheMileageOfACarThatGivesNoVin() = runTest {
        carSays(movingAt60)
        val watch = drivingTheCivic()
        tellTheMileage(wallClock - 1.days)
        testScheduler.advanceTimeBy(60.minutes)
        assertEquals(EstimateBasis.RecordedDrives, mileage()?.estimated?.basis)
        watch.disconnect()
        runCurrent()
        assertEquals(OdometerSource.Estimated, mileage()?.current?.source)
        assertTrue(checkNotNull(mileage()?.current).miles.value in 200_036..200_037, "at ${mileage()?.current}")
    }

    @Test
    fun onlyThePartOfTheDriveAfterTheMileageWasGivenCounts() = runTest {
        carSays(movingAt60)
        val watch = drivingTheCivic()
        tellTheMileage(wallClock + 30.minutes)
        testScheduler.advanceTimeBy(60.minutes)
        watch.disconnect()
        runCurrent()
        assertTrue(checkNotNull(mileage()?.current).miles.value in 200_017..200_018, "at ${mileage()?.current}")
    }

    @Test
    fun aDriveInAGuestCarLeavesTheMileageAlone() = runTest {
        garage.update { it.add(civic, "Civic") }
        tellTheMileage(wallClock - 1.days)
        carSays(movingAt60)
        val watch = watch()
        watch.scanning.read(obdLink, ScanUse.Guest(SinceClearedAsk.Skip))
        testScheduler.advanceTimeBy(20.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(Miles(200_000), mileage()?.current?.miles)
    }

    @Test
    fun aDriveMovesToTheCarTheUserScansOnTheWay() = runTest {
        val corolla = CarId("corolla")
        carSays(movingAt60)
        val watch = drivingTheCivic()
        garage.update { it.add(corolla, "Corolla").select(civic) }
        garage.update { it.readOdometer(corolla, OdometerReading(Miles(90_000), wallClock - 1.days, OdometerSource.Told)) }
        tellTheMileage(wallClock - 1.days)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(1, drives().size)
        assertEquals(OdometerSource.Estimated, mileage()?.current?.source)
        assertTrue(watch.scanNow(corolla).carAnswered)
        testScheduler.advanceTimeBy(20.minutes)
        watch.disconnect()
        runCurrent()
        assertEquals(emptyList(), drives())
        assertEquals(1, book.startTimes(corolla).size)
        assertEquals(Miles(200_000), mileage()?.current?.miles)
        assertTrue(checkNotNull(garage.load().car(corolla)?.odometers?.current).miles.value in 90_017..90_019)
    }

    @Test
    fun onlyAVinOrTheUserMakesTheCarOfADriveSure() = runTest {
        val corolla = CarId("corolla")
        garage.update { it.add(corolla, "Corolla", corollaVin).add(civic, "Civic") }
        val onAdapter = CarOnAdapter(garage)
        onAdapter.linkOpened(adapter = null)
        assertEquals(DriveCar.Likely(null), onAdapter.driveCar())
        onAdapter.answered(Reading.NotRead.NoData)
        assertEquals(DriveCar.Likely(civic), onAdapter.driveCar())
        onAdapter.answered(Reading.Read(corollaVin))
        assertEquals(DriveCar.Sure(corolla), onAdapter.driveCar())
        onAdapter.answered(Reading.Read(civicVin))
        assertEquals(DriveCar.New(civicVin), onAdapter.driveCar())
    }

    @Test
    fun aCarThatTurnsOutToBeAGuestTakesItsMilesBack() = runTest {
        val watch = drivingTheCivic()
        tellTheMileage(wallClock - 1.days)
        carSays(movingAt60)
        testScheduler.advanceTimeBy(20.minutes)
        assertEquals(OdometerSource.Estimated, mileage()?.current?.source)
        watch.callOnGuest()
        watch.scanning.read(obdLink, ScanUse.Guest(SinceClearedAsk.Skip))
        testScheduler.advanceTimeBy(5.minutes)
        assertEquals(Miles(200_000), mileage()?.current?.miles)
    }

    @Test
    fun theDrivenDistanceOutlivesARestart() = runTest {
        val file = MemoryFile()
        val speeds = (0..360).map { DriveSample(it * 10, 80.5) }
        fun drive(started: Instant) = RecordedDrive(civic, started, started + 1.hours, mapOf(LivePid.VehicleSpeed to speeds), emptyList())
        val told = OdometerReading(Miles(200_000), wallClock, OdometerSource.Told)
        SavedGarage(GarageStore(file, KeptCopies())).update { it.add(civic, "Civic").readOdometer(civic, told).drove(drive(wallClock + 1.days)) }
        val restarted = SavedGarage(GarageStore(file, KeptCopies())).load()
        assertEquals(Miles(200_050), restarted.car(civic)?.odometers?.current?.miles)
        assertEquals(Miles(200_050), restarted.drove(drive(wallClock + 1.days)).car(civic)?.odometers?.current?.miles)
        assertEquals(Miles(200_100), restarted.drove(drive(wallClock + 2.days)).car(civic)?.odometers?.current?.miles)
    }
}
