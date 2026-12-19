package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class LinkFixTest {
    private val now = Instant.parse("2027-01-10T15:00:00Z")
    private val lean = CallDiagnosis(listOf("P0171"), listOf(RepairKind.VacuumLeak, RepairKind.FrontOxygenSensor))
    private val o2Sensor = ServiceEntry(ServiceWork.Described.of("replaced the front O2 sensor")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.Call)

    private fun gti(open: List<CallDiagnosis>, vararg log: ServiceEntry) =
        gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = log.toList(), openDiagnoses = open))

    private suspend fun run(tool: OttoTool, car: CarSnapshot, book: MaintenanceBook, vararg arguments: Pair<String, String>) =
        OttoTool.answer(ModelEvent.ToolCall(tool.toolName, mapOf(*arguments)), toolPorts(car = car, book = RecordingBook(), maintenance = book), Units.UsCustomary, now, TimeZone.UTC)

    private suspend fun logRepair(car: CarSnapshot, vararg work: Pair<String, String> = arrayOf("item" to "other", "work" to "replaced the front O2 sensor")) =
        run(OttoTool.LogService, car, RecordingMaintenance(), *work, "done_on" to "2027-01-10")

    private suspend fun link(car: CarSnapshot, book: RecordingMaintenance, code: String = "P0171", kind: String = "front_oxygen_sensor") =
        run(OttoTool.LinkFix, car, book, "code" to code, "kind" to kind).told

    @Test
    fun aRepairLoggedWhileADiagnosisIsOpenAsksWhetherItWasForThatCode() = runTest {
        val answer = logRepair(gti(listOf(lean)))
        assertTrue(answer is ToolAnswer.Told, answer.toString())
        assertTrue("Was that for the P0171?" in answer.told, answer.told)
        assertTrue("link_fix" in answer.told, answer.told)
    }

    @Test
    fun aRepairWithNoOpenDiagnosisOrARoutineServiceSavesWithoutTheQuestion() = runTest {
        val answers = listOf(
            logRepair(gti(emptyList())),
            logRepair(gti(listOf(lean)), "item" to "oil_change"),
        )
        answers.forEach { assertTrue(it is ToolAnswer.Saved && "link_fix" !in it.told, it.toString()) }
    }

    @Test
    fun linkFixLinksTheEntrySavedLastOnACall() = runTest {
        val book = RecordingMaintenance(logged = listOf(oilInSeptember, o2Sensor))
        val told = link(gti(listOf(lean), oilInSeptember, o2Sensor), book)
        assertEquals(listOf(Triple(NumberedEntry(1, o2Sensor), "P0171", RepairKind.FrontOxygenSensor)), book.links)
        assertTrue(told.startsWith("Linked the repair to P0171"), told)
    }

    @Test
    fun aCodeWithNoOpenDiagnosisNamesTheOpenOnes() = runTest {
        val book = RecordingMaintenance(logged = listOf(o2Sensor))
        assertEquals(
            "Nothing was linked: the car has no open diagnosis for P0420. Its open diagnoses are for P0171.",
            link(gti(listOf(lean), o2Sensor), book, code = "p0420"),
        )
        assertEquals(emptyList(), book.links)
    }

    @Test
    fun aKindNotInTheListAsksForOneThatIs() = runTest {
        val book = RecordingMaintenance(logged = listOf(o2Sensor))
        assertEquals(
            "Nothing was linked: kind must be one of the listed repair kinds. Send other if none fits.",
            link(gti(listOf(lean), o2Sensor), book, kind = "oxygen sensor"),
        )
        assertEquals(emptyList(), book.links)
    }

    @Test
    fun withNoRepairSavedOnACallNothingIsLinked() = runTest {
        val book = RecordingMaintenance(logged = listOf(tiresInNovember))
        assertFalse(link(gti(listOf(lean), tiresInNovember), book).startsWith("Linked"))
        assertEquals(emptyList(), book.links)
    }

    @Test
    fun theModelIsOfferedEveryRepairKind() {
        val kind = OttoTool.LinkFix.parameters(Units.UsCustomary).single { it.name == "kind" }.type
        assertEquals(ParameterType.OneOf(RepairKind.entries.map { it.wire }), kind)
    }
}
