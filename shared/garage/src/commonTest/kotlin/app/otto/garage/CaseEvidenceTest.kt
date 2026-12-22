package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.EntryDetails
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.OutsideAir
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class CaseEvidenceTest {
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val p0420 = DtcCode.parse("P0420")!!
    private val call = Instant.parse("2027-01-07T18:00:00Z")
    private val fixedOn = Instant.parse("2027-01-10T00:00:00Z")
    private val cold = OutsideAir(celsius = -4.0, pressureKpa = 101.0)
    private val sensor = ServiceEntry(
        ServiceWork.Described.of("Replaced the MAF sensor")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.App, EntryDetails(cost = Money.ofCents(12_550)),
    )

    private fun Garage.scanned(at: Instant, vararg stored: String, outside: OutsideAir? = null, frame: Reading<FreezeFrame>? = null): Garage {
        val scan = Scan(at, carScan(stored = codes(*stored)).copy(outside = outside, freezeFrame = frame))
        return (receive(scan, FilingTarget.UserPicked(civic)) as Received.Saved).garage
    }

    private fun Garage.diagnosed(at: Instant = call): Garage = diagnosed(civic, at, setOf(p0171), listOf(RepairKind.MafSensor))

    private fun Garage.fixed(): Garage = logService(civic, sensor, FixFor(p0171, RepairKind.MafSensor))

    private fun Garage.answered(worked: RepairWorked, at: Instant): Garage =
        repairAnswered(civic, call, RepairKind.MafSensor, DriverAnswer(worked, at, AnsweredBy.Voice))

    private fun Garage.evidence(): CaseEvidence? = car(civic)!!.diagnoses.single().evidence

    private fun Garage.sentEvidence(): OutcomeEvidence? = dueAs("id-1").dueOutcomes().single().evidence

    private fun car() = Garage().add(civic, "Civic")

    private fun storedFrame(code: DtcCode) =
        Reading.Read(FreezeFrame.Stored(code, mapOf(LivePid.EngineSpeed to Reading.Read(812.5), LivePid.EngineLoad to Reading.NotRead.NoData), OxygenSensorLayout.Unknown))

    private fun clean(at: Instant, stored: List<DtcCode> = emptyList()) = CaseSnapshot(at, stored, emptyList(), emptyList())

    @Test
    fun anUnchangedCodeKeepsItsLastSavedScanHoweverOldButNotThatDaysWeather() {
        val garage = car().scanned(call - 30.days, "P0171", outside = cold, frame = storedFrame(p0171)).diagnosed()
        assertEquals(
            CaseEvidence(clean(call, listOf(p0171)).copy(frame = CaseFrame(p0171, mapOf(LivePid.EngineSpeed to 812.5)))),
            garage.evidence(),
        )
    }

    @Test
    fun aDiagnosisKeepsWhatItsNewestRecentScanRead() {
        val garage = car().scanned(call - 2.days, "P0420").scanned(call - 1.days, "P0171", outside = cold, frame = storedFrame(p0171)).diagnosed()
        assertEquals(
            CaseEvidence(clean(call, listOf(p0171)).copy(frame = CaseFrame(p0171, mapOf(LivePid.EngineSpeed to 812.5)), outside = cold)),
            garage.evidence(),
        )
    }

    @Test
    fun aListThatWasNotReadIsUnknownAndNotEmpty() {
        val scan = Scan(call - 1.days, carScan(stored = codes("P0171"), permanent = Reading.NotRead.NoData))
        val garage = (car().receive(scan, FilingTarget.UserPicked(civic)) as Received.Saved).garage.diagnosed()
        assertEquals(listOf(emptyList(), null), garage.evidence()?.before?.run { listOf(pending, permanent) })
    }

    @Test
    fun aFreezeFrameOfAnotherCodeIsLeftOut() {
        val garage = car().scanned(call - 1.days, "P0420", "P0171", frame = storedFrame(p0420)).diagnosed()
        assertNull(garage.evidence()?.before?.frame)
    }

    @Test
    fun aScanOlderThanAWeekWithoutTheCodeSaysNothingAboutTheDiagnosis() {
        val garages = listOf(call - 7.days, call - 7.days - 1.minutes).map { car().scanned(it, "P0420").diagnosed().evidence()?.before }
        assertEquals(listOf(clean(call, listOf(p0420)), CaseSnapshot(call)), garages)
    }

    @Test
    fun aScanMadeDuringTheCallCountsButNotOneMadeLongAfterIt() {
        val during = car().scanned(call + 5.minutes, "P0171").scanned(call + 1.days, "P0171", "P0420").diagnosed()
        assertEquals(clean(call, listOf(p0171)), during.evidence()?.before)
    }

    @Test
    fun aScanThatFoundTheCodeSaysMoreThanTheOneAfterTheCodesWereCleared() {
        val garage = car().scanned(call - 1.days, "P0171", outside = cold).scanned(call + 5.minutes).diagnosed()
        assertEquals(clean(call, listOf(p0171)).copy(outside = cold), garage.evidence()?.before)
    }

    @Test
    fun aDiagnosisWithNoCodeKeepsTheNewestScanWithoutAFrame() {
        val garage = car().scanned(call - 1.days, "P0171", frame = storedFrame(p0171)).diagnosed(civic, call, emptySet(), listOf(RepairKind.OilPanGasket), Symptom.Leak)
        assertEquals(clean(call, listOf(p0171)), garage.evidence()?.before)
    }

    @Test
    fun aRepeatedDiagnosisStartsFromTheNewestStateOfTheCar() {
        val again = call + 2.days
        val garage = car().scanned(call - 1.days, "P0171").diagnosed().scanned(again - 1.minutes, "P0171", "P0420", outside = cold).diagnosed(again)
        assertEquals(CaseEvidence(clean(again, listOf(p0171, p0420)).copy(outside = cold)), garage.evidence())
    }

    @Test
    fun theScanThatConfirmsAFixIsTheAfterAndSoIsTheOneThatRaisesIt() {
        val confirmedAt = fixedOn + 14.days
        val confirmed = car().diagnosed().fixed().scanned(confirmedAt, outside = cold)
        assertEquals(clean(confirmedAt).copy(outside = cold), confirmed.evidence()?.after)

        val raisedAt = fixedOn + 15.days
        val finished = Scan(raisedAt, carScan(readiness = readiness(false, Monitor.Misfire to MonitorState.Complete)))
        val raised = (confirmed.receive(finished, FilingTarget.UserPicked(civic)) as Received.Saved).garage
        assertEquals(FixGrade.Gold, raised.dueAs("id-1").dueOutcomes().single().grade)
        assertEquals(clean(raisedAt), raised.evidence()?.after)
        assertEquals(clean(raisedAt), raised.scanned(raisedAt + 1.days).evidence()?.after)
    }

    @Test
    fun theScanThatFindsTheCodeAgainIsTheAfterAndNamesTheCodesBack() {
        val failedAt = fixedOn + 5.days
        val garage = car().diagnosed().fixed().scanned(fixedOn + 2.days).scanned(failedAt, "P0171", "P0420", frame = storedFrame(p0171))
        assertEquals(clean(failedAt, listOf(p0171, p0420)).copy(frame = CaseFrame(p0171, mapOf(LivePid.EngineSpeed to 812.5))), garage.evidence()?.after)
        assertEquals(setOf(p0171), garage.sentEvidence()?.codesBack)
    }

    @Test
    fun aDriversVerdictTakesTheNewestScanAfterTheFixAndALaterScanThatDoubtsItReplacesIt() {
        val said = fixedOn + 3.days
        val unscanned = car().scanned(fixedOn - 1.days, "P0171").diagnosed().fixed().answered(RepairWorked.No, said)
        assertEquals(CaseSnapshot(said), unscanned.evidence()?.after)

        val scanned = car().diagnosed().fixed().scanned(fixedOn + 1.days, "P0171", outside = cold).answered(RepairWorked.No, said)
        assertEquals(clean(said, listOf(p0171)).copy(outside = cold), scanned.evidence()?.after)

        val doubted = unscanned.scanned(fixedOn + 20.days)
        assertEquals(clean(fixedOn + 20.days), doubted.evidence()?.after)
    }

    @Test
    fun deletingTheRepairDropsTheAfterAndKeepsTheBefore() {
        val confirmed = car().scanned(call - 1.days, "P0171").diagnosed().fixed().scanned(fixedOn + 14.days)
        assertEquals(CaseEvidence(clean(call, listOf(p0171))), confirmed.deleteService(civic, 0, sensor).evidence())
    }

    @Test
    fun aDiagnosisMadeBeforeThisVersionNeverGetsEvidence() = runTest {
        val file = MemoryFile()
        file.text = """{"cars":[{"id":"civic","name":"Civic","diagnoses":[{"call":${call.toEpochMilliseconds()},"codes":["P0171"],"kinds":["maf_sensor"],"state":"Open","outcome":"Sent","outcomeId":"id-1"}]}]}"""
        val old = GarageStore(file, KeptCopies()).load().garage
        val stages = listOf(old.fixed(), old.fixed().scanned(fixedOn + 14.days), old.fixed().answered(RepairWorked.No, fixedOn + 1.days))
        assertEquals(listOf(null, null, null), stages.map { it.evidence() })
        assertEquals(listOf(null, null, null), stages.map { it.sentEvidence() })
        assertEquals(CaseEvidence(CaseSnapshot(call + 1.days)), old.diagnosed(call + 1.days).evidence())
    }

    @Test
    fun theCaseSendsTheMilesToTheNearestFiveThousandAndWhatTheRepairCost() {
        val rounded = listOf(82_499 to 80_000, 82_500 to 85_000, 84_210 to 85_000, 1_200 to 0).associate { (miles, _) ->
            miles to car().readOdometer(civic, OdometerReading(Miles(miles), call - 1.days, OdometerSource.Told)).diagnosed().sentEvidence()?.miles?.value
        }
        assertEquals(mapOf<Int, Int?>(82_499 to 80_000, 82_500 to 85_000, 84_210 to 85_000, 1_200 to 0), rounded)
        assertEquals(listOf(null, Money.ofCents(12_550)), listOf(car().diagnosed(), car().diagnosed().fixed()).map { it.sentEvidence()?.cost })
    }

    @Test
    fun theEvidenceComesBackAfterARestartAndAReadingThisVersionDoesNotKnowIsDropped() = runTest {
        val file = MemoryFile()
        val summary = mapOf(LivePid.CoolantTemperature to ReadingSummary(41.0, 88.0, 93.5, 700))
        val failed = car().scanned(call - 1.days, "P0171", outside = cold, frame = storedFrame(p0171)).diagnosed().fixed().scanned(fixedOn + 1.days).scanned(fixedOn + 2.days, "P0171")
        val garage = failed.decideOutcomes(send = true, failed.undecidedWindows().associateWith { summary }) { "id-1" }
        assertEquals(listOf(summary, summary), garage.evidence()?.run { listOf(before.readings, after?.readings) })
        GarageStore(file, KeptCopies()).save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, KeptCopies()).load())

        file.text = checkNotNull(file.text).replace("\"CoolantTemperature\"", "\"FluxTemperature\"").replace("\"EngineSpeed\":812.5", "\"FluxSpeed\":812.5")
        val reread = GarageStore(file, KeptCopies()).load()
        assertEquals(emptyList(), reread.problems)
        assertEquals(CaseFrame(p0171, emptyMap()) to emptyMap(), reread.garage.evidence()?.before?.run { frame to readings })
    }
}
