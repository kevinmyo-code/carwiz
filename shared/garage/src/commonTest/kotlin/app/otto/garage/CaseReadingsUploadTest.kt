package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class CaseReadingsUploadTest {
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val call = Instant.parse("2027-01-07T18:00:00Z")
    private val fixedOn = Instant.parse("2027-01-10T00:00:00Z")
    private val sensor = ServiceEntry(ServiceWork.Described.of("Replaced the MAF sensor")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.App)
    private val files = MemoryDriveFiles()
    private val book = DriveBook(files)
    private val server = FakeOutcomeUploads()
    private val helping = MutableStateFlow(true)
    private val logged = mutableListOf<String>()
    private val read = mutableListOf<DriveWindow>()
    private var readings = CaseReadings { book.newestReadings(it) }
    private val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))

    private suspend fun drove(started: Instant, trims: List<Double>, car: CarId = civic) = book.save(
        RecordedDrive(
            car,
            started,
            started + 20.minutes,
            mapOf(
                LivePid.LongTermFuelTrimBank1 to trims.mapIndexed(::DriveSample),
                LivePid.VehicleSpeed to listOf(DriveSample(0, 140.0)),
                LivePid.CoolantTemperature to emptyList(),
            ),
            emptyList(),
        ),
    )

    private fun trims(low: Double, middle: Double, high: Double, samples: Int) = mapOf(LivePid.LongTermFuelTrimBank1 to ReadingSummary(low, middle, high, samples))

    private fun diagnosed(): Garage = Garage().add(civic, "Civic").diagnosed(civic, call, setOf(p0171), listOf(RepairKind.MafSensor))

    private fun Garage.fixed(): Garage = logService(civic, sensor, FixFor(p0171, RepairKind.MafSensor))

    private fun Garage.scanned(at: Instant, vararg stored: String): Garage =
        (receive(Scan(at, carScan(stored = codes(*stored))), FilingTarget.UserPicked(civic)) as Received.Saved).garage

    private suspend fun TestScope.started(garage: Garage) {
        saved.update { garage }
        val uploader = OutcomeUploader(saved, server, { read += it; readings.ofNewestDrive(it) }, helping, DebugLog { _, message -> logged += message }, newId = { "id-1" })
        backgroundScope.launch { uploader.run() }
        runCurrent()
    }

    private suspend fun TestScope.change(change: (Garage) -> Garage) {
        saved.update(change)
        runCurrent()
    }

    private fun sentReadings() = server.received.map { it.evidence?.before?.readings to it.evidence?.after?.readings }

    @Test
    fun aCaseSendsTheLowestMiddleAndHighestOfTheNewestDriveOfTheWeekBeforeTheDiagnosis() = runTest {
        drove(call - 8.days, listOf(1.0))
        drove(call - 2.days, listOf(2.0))
        drove(call - 3.hours, listOf(14.0, 9.0, 12.0, 21.0))
        drove(call + 1.hours, listOf(3.0))
        drove(call - 1.hours, listOf(4.0), car = CarId("truck"))
        started(diagnosed())
        assertEquals(listOf(trims(9.0, 13.0, 21.0, 4) to null), sentReadings())
    }

    @Test
    fun aDriveOlderThanAWeekIsLeftOut() = runTest {
        drove(call - 8.days, listOf(1.0))
        started(diagnosed())
        assertEquals(listOf<Pair<Any?, Any?>>(null to null), sentReadings())
    }

    @Test
    fun aJudgedCaseAddsTheNewestDriveBetweenTheRepairAndTheResultAndKeepsTheOneBefore() = runTest {
        drove(call - 1.hours, listOf(14.0))
        started(diagnosed())
        drove(fixedOn - 1.hours, listOf(15.0))
        drove(fixedOn + 1.days, listOf(5.0))
        drove(fixedOn + 13.days, listOf(1.0, 2.0, 3.0))
        change { it.fixed() }
        book.prune(keepFrom = fixedOn)
        change { it.scanned(fixedOn + 14.days) }
        drove(fixedOn + 15.days, listOf(9.0))
        val before = trims(14.0, 14.0, 14.0, 1)
        assertEquals(listOf(before to null, before to null, before to trims(1.0, 2.0, 3.0, 3)), sentReadings())
    }

    @Test
    fun movingTheRepairToAnotherDayReadsTheDrivesAfterItAgain() = runTest {
        drove(fixedOn + 1.days, listOf(5.0))
        started(diagnosed().fixed().scanned(fixedOn + 20.days))
        change { it.editService(civic, 0, sensor, sensor.copy(done = DoneWhen.On(LocalDate(2027, 1, 13)))) }
        assertEquals(listOf(trims(5.0, 5.0, 5.0, 1), null), sentReadings().map { it.second })
    }

    @Test
    fun noDriveIsReadForACaseThatIsNotSent() = runTest {
        drove(call - 1.hours, listOf(14.0))
        helping.value = false
        started(diagnosed())
        helping.value = true
        runCurrent()
        change { it.fixed() }
        assertEquals(emptyList(), read)
        assertEquals(emptyList(), server.received)
        assertEquals(null, saved.garage.value!!.car(civic)!!.diagnoses.single().evidence?.before?.readings)
    }

    @Test
    fun aDriveThatCannotBeReadIsPassedOverAndNeverHoldsBackTheCase() = runTest {
        drove(call - 2.days, listOf(2.0))
        drove(call - 1.days, listOf(3.0))
        files.texts[files.texts.keys.max()] = "{ not a drive"
        started(diagnosed())
        assertEquals(listOf(trims(2.0, 2.0, 2.0, 1) to null), sentReadings())
    }

    @Test
    fun aFolderThatCannotBeReadIsLoggedAndTheCaseGoesWithoutReadings() = runTest {
        readings = CaseReadings { error("the disk is gone") }
        started(diagnosed())
        assertEquals(listOf<Pair<Any?, Any?>>(null to null), sentReadings())
        assertEquals(listOf("drives not read for a diagnosis outcome, sent without them: IllegalStateException"), logged)
    }

    @Test
    fun aCaseThatChangesWhileItsDrivesAreReadIsSentOnceAsItIsNow() = runTest {
        val gate = CompletableDeferred<Unit>()
        drove(call - 1.hours, listOf(14.0))
        drove(fixedOn + 1.days, listOf(5.0))
        readings = CaseReadings { window ->
            gate.await()
            book.newestReadings(window)
        }
        started(diagnosed())
        change { it.fixed().scanned(fixedOn + 14.days) }
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf(trims(14.0, 14.0, 14.0, 1) to trims(5.0, 5.0, 5.0, 1)), sentReadings())
        assertEquals(OutcomeCopy.Sent("id-1"), saved.garage.value!!.car(civic)!!.diagnoses.single().upload)
    }

    @Test
    fun newEvidenceAloneSendsNothingAgainEvenWhileTheCaseIsOnItsWay() = runTest {
        val gate = CompletableDeferred<Unit>()
        server.answering = gate
        started(diagnosed())
        change { garage ->
            garage.copy(cars = garage.cars.map { car -> car.copy(diagnoses = car.diagnoses.map { it.after(Scan(call, carScan()), call) }) })
        }
        gate.complete(Unit)
        runCurrent()
        assertEquals(1, server.received.size)
        assertEquals(OutcomeCopy.Sent("id-1"), saved.garage.value!!.car(civic)!!.diagnoses.single().upload)
    }
}
