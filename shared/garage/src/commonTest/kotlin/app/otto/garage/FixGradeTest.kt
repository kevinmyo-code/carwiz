package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

class FixGradeTest {
    private val civic = CarId("civic")
    private val p0302 = DtcCode.parse("P0302")!!
    private val fixedDay = LocalDate(2027, 1, 10)
    private val fixedOn = Instant.parse("2027-01-10T00:00:00Z")
    private val diagnosedOn = fixedOn - 3.days
    private val newCoil = logged(ServiceWork.Described.of("New coil")!!, day = 0)
    private val finished = readiness(false, Monitor.Misfire to MonitorState.Complete, Monitor.Catalyst to MonitorState.Complete)
    private val unfinished = readiness(false, Monitor.Misfire to MonitorState.Complete, Monitor.Catalyst to MonitorState.Incomplete)
    private val notRead: Reading<Readiness> = Reading.NotRead.NoData

    private fun logged(work: ServiceWork, day: Int) = ServiceEntry(work, DoneWhen.On(fixedDay.plus(DatePeriod(days = day))), null, EntrySource.App)

    private fun described(text: String, day: Int) = logged(ServiceWork.Described.of(text)!!, day)

    private fun misfire(): Garage = Garage().add(civic, "Civic").diagnosed(civic, diagnosedOn, setOf(p0302), listOf(RepairKind.IgnitionCoil, RepairKind.SparkPlugs))

    private fun coilFixed(): Garage = misfire().logService(civic, newCoil).fixed(civic, p0302, Fix(FixSource.Logged(newCoil), RepairKind.IgnitionCoil))

    private fun gasketFixed(): Garage = Garage().add(civic, "Civic")
        .diagnosed(civic, diagnosedOn, emptySet(), listOf(RepairKind.OilPanGasket), Symptom.Leak)
        .answered(RepairWorked.NotSure, day = 0, RepairKind.OilPanGasket)

    private fun Garage.answered(worked: RepairWorked, day: Int, kind: RepairKind = RepairKind.IgnitionCoil): Garage =
        repairAnswered(civic, diagnosedOn, kind, DriverAnswer(worked, fixedOn + day.days, AnsweredBy.Tap))

    private fun Garage.scanned(day: Int, vararg stored: String, readiness: Reading<Readiness> = unfinished): Garage =
        (receive(Scan(fixedOn + day.days, carScan(stored = codes(*stored), readiness = readiness)), FilingTarget.UserPicked(civic)) as Received.Saved).garage

    private fun Garage.refreshed(day: Int, readiness: Reading<Readiness>): Garage =
        refresh(Scan(fixedOn + day.days, carScan(readiness = readiness)), onAdapter = civic)

    private fun Garage.logs(entry: ServiceEntry): Garage = logService(civic, entry)

    private fun Garage.grade(): FixGrade? = car(civic)!!.let { it.diagnoses.single().grade(it.maintenance.entries) }

    private fun Garage.sent(): Garage = decideOutcomes(send = true) { "id-7" }.let { due -> due.outcomeCopied(due.dueOutcomes().single(), OutcomeCopy.Sent("id-7")) }

    private fun Garage.queued(): OutcomeCopy = car(civic)!!.diagnoses.single().upload

    private fun assertGrades(vararg cases: Triple<String, FixGrade?, Garage>) =
        assertEquals(cases.associate { (name, grade) -> name to grade }, cases.associate { (name, _, garage) -> name to garage.grade() })

    @Test
    fun eachResultGetsTheGradeItsProofEarns() = assertGrades(
        Triple("not fixed yet", null, misfire()),
        Triple("fixed, no answer", null, coilFixed()),
        Triple("fixed, not sure", null, coilFixed().answered(RepairWorked.NotSure, 2)),
        Triple("clean with the monitors finished", FixGrade.Gold, coilFixed().scanned(14, readiness = finished)),
        Triple("clean with a monitor unfinished", FixGrade.Silver, coilFixed().scanned(14)),
        Triple("clean with no monitor supported", FixGrade.Silver, coilFixed().scanned(14, readiness = readiness())),
        Triple("clean with the monitors not read", FixGrade.Silver, coilFixed().scanned(14, readiness = notRead)),
        Triple("the code came back", FixGrade.Gold, coilFixed().scanned(2).scanned(5, "P0302")),
        Triple("a code, and the driver says it worked", FixGrade.Bronze, coilFixed().answered(RepairWorked.Yes, 2)),
        Triple("a code, and the driver says it did not work", FixGrade.Bronze, coilFixed().answered(RepairWorked.No, 2)),
        Triple("no code, worked, asked too soon", FixGrade.Bronze, gasketFixed().answered(RepairWorked.Yes, 13, RepairKind.OilPanGasket)),
        Triple("no code, still fixed after two weeks", FixGrade.Silver, gasketFixed().answered(RepairWorked.Yes, 14, RepairKind.OilPanGasket)),
        Triple("no code, did not work", FixGrade.Bronze, gasketFixed().answered(RepairWorked.No, 20, RepairKind.OilPanGasket)),
    )

    @Test
    fun aLaterCleanScanWithFinishedMonitorsRaisesSilverToGold() = assertGrades(
        Triple("finished later", FixGrade.Gold, coilFixed().scanned(14).scanned(20, readiness = finished)),
        Triple("unfinished again after gold", FixGrade.Gold, coilFixed().scanned(14, readiness = finished).scanned(20)),
        Triple("the code came back first", FixGrade.Silver, coilFixed().scanned(14).scanned(18, "P0302").scanned(20, readiness = finished)),
        Triple("a refresh that keeps no scan", FixGrade.Gold, coilFixed().scanned(3, readiness = finished).refreshed(15, finished)),
    )

    @Test
    fun anotherRepairNearTheFixSetsTheResultAside() = assertGrades(
        Triple("a week before", FixGrade.SetAside, coilFixed().logs(described("New plugs", -7)).scanned(14)),
        Triple("a week after", FixGrade.SetAside, coilFixed().scanned(14, readiness = finished).logs(described("New plugs", 7))),
        Triple("the same day as a driver's yes", FixGrade.SetAside, coilFixed().answered(RepairWorked.Yes, 2).logs(described("New plugs", 2))),
        Triple("more than a week before", FixGrade.Silver, coilFixed().logs(described("New plugs", -8)).scanned(14)),
        Triple("more than a week after", FixGrade.Silver, coilFixed().scanned(14).logs(described("New plugs", 8))),
        Triple("after the code came back", FixGrade.Gold, coilFixed().scanned(2).scanned(4, "P0302").logs(described("New plugs", 6))),
        Triple("before any result", null, coilFixed().logs(described("New plugs", 1))),
    )

    @Test
    fun aListedServiceSetsTheResultAsideOnlyWhenItCanCureAnEngineProblem() = ServiceItem.entries.forEach { item ->
        val expected = if (item.canCureAnEngineProblem) FixGrade.SetAside else FixGrade.Silver
        assertEquals(expected, coilFixed().logs(logged(ServiceWork.Listed(item), day = 1)).scanned(14).grade(), item.name)
    }

    @Test
    fun aRepairLoggedTwiceIsTwoRepairs() = assertEquals(FixGrade.SetAside, coilFixed().logs(newCoil).scanned(14).grade())

    @Test
    fun scansThatStayCleanAgainstADriversNoSetTheResultAside() {
        val didNotWork = coilFixed().answered(RepairWorked.No, 2)
        assertGrades(
            Triple("clean before two weeks", FixGrade.Bronze, didNotWork.scanned(13)),
            Triple("clean at two weeks", FixGrade.SetAside, didNotWork.scanned(14)),
            Triple("clean, then the code came back", FixGrade.Bronze, didNotWork.scanned(14).scanned(16, "P0302")),
            Triple("the code was there after two weeks", FixGrade.Bronze, didNotWork.scanned(15, "P0302").scanned(30)),
            Triple("cleared a week ago", FixGrade.Bronze, didNotWork.cleared(civic, CodeClear(fixedOn + 10.days, listOf(p0302), ClearEnd.Cleared, null)).scanned(17)),
        )
    }

    @Test
    fun aGradeThatChangesQueuesTheResultAgainUnderTheSameId() {
        val silver = coilFixed().scanned(14).sent()
        assertEquals(OutcomeCopy.Sent("id-7"), silver.scanned(15).queued())
        assertEquals(OutcomeCopy.Undecided("id-7"), silver.scanned(20, readiness = finished).queued())
        assertEquals(OutcomeCopy.Undecided("id-7"), silver.logs(described("New plugs", 1)).queued())
        assertEquals(OutcomeCopy.Sent("id-7"), silver.logs(described("New wipers", 9)).queued())
        val aside = silver.logs(described("New plugs", 1)).sent()
        assertEquals(OutcomeCopy.Undecided("id-7"), aside.deleteService(civic, 1, described("New plugs", 1)).queued())
        assertEquals(OutcomeCopy.Undecided("id-7"), aside.editService(civic, 1, described("New plugs", 1), described("New plugs", 9)).queued())
    }

    @Test
    fun aWithheldResultStaysWithheldWhenItsGradeChanges() {
        val withheld = coilFixed().scanned(14).withholdOutcomes()
        assertEquals(OutcomeCopy.Withheld, withheld.scanned(20, readiness = finished).queued())
        assertEquals(OutcomeCopy.Withheld, withheld.logs(described("New plugs", 1)).queued())
    }

    @Test
    fun eachGradeComesBackAfterARestart() = runTest {
        val cases = listOf(
            coilFixed().scanned(14, readiness = finished),
            coilFixed().scanned(14),
            coilFixed().answered(RepairWorked.Yes, 2),
            coilFixed().answered(RepairWorked.No, 2).scanned(14),
        )
        cases.forEach { garage ->
            val file = MemoryFile()
            GarageStore(file, KeptCopies()).save(garage)
            val load = GarageStore(file, KeptCopies()).load()
            assertEquals(LoadedGarage(garage, problems = emptyList()), load)
            assertEquals(garage.grade(), load.garage.grade())
        }
    }

    private val savedFix = """"fix":{"description":"New coil","source":"App","doneOn":"2027-01-10"},"fixKind":"ignition_coil""""

    private suspend fun savedBefore(rest: String): LoadedGarage {
        val file = MemoryFile()
        file.text = """{"cars":[{"id":"civic","name":"Civic","diagnoses":[{"call":1,"codes":["P0302"],"kinds":["ignition_coil"],$rest,"outcome":"Sent","outcomeId":"id-7"}]}]}"""
        return GarageStore(file, KeptCopies()).load()
    }

    @Test
    fun aResultSavedBeforeGradesLoadsWithNothingQueuedAndCanStillBeRaised() = runTest {
        val load = savedBefore(""""state":"Confirmed",$savedFix,"endedAt":${(fixedOn + 14.days).toEpochMilliseconds()},"proof":"Scan"""")
        assertEquals(emptyList(), load.problems)
        assertEquals(FixGrade.Silver, load.garage.grade())
        assertEquals(OutcomeCopy.Sent("id-7"), load.garage.queued())
        val raised = load.garage.scanned(30, readiness = finished)
        assertEquals(FixGrade.Gold, raised.grade())
        assertEquals(OutcomeCopy.Undecided("id-7"), raised.queued())
    }

    @Test
    fun aSavedResultWithProofItCannotHaveIsAProblem() = runTest {
        val ended = """"endedAt":${(fixedOn + 14.days + 1.hours).toEpochMilliseconds()}"""
        val garbled = listOf(
            """"state":"Confirmed",$savedFix,$ended,"proof":"Driver","monitorsFinished":true""",
            """"state":"Confirmed",$savedFix,$ended,"proof":"Scan","scansStayClean":true""",
            """"state":"Failed",$savedFix,$ended,"proof":"Scan","codesBack":["P0302"],"scansStayClean":true""",
            """"state":"Failed",$savedFix,$ended,"proof":"Driver","monitorsFinished":true""",
        )
        assertEquals(garbled.map { 1 }, garbled.map { savedBefore(it).problems.size })
    }
}
