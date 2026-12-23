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
        gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = log.toList(), openCodedDiagnoses = open))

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
    fun linkFixSkipsAServiceSavedAfterTheRepair() = runTest {
        val book = RecordingMaintenance(logged = listOf(o2Sensor, oilInSeptember))
        link(gti(listOf(lean), o2Sensor, oilInSeptember), book)
        assertEquals(listOf(Triple(NumberedEntry(0, o2Sensor), "P0171", RepairKind.FrontOxygenSensor)), book.links)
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
    fun theDeclarationKeepsTheKindsTheModelGatesWereRunWith() {
        val kinds = listOf(
            "vacuum_leak", "air_intake", "maf_sensor", "map_sensor", "intake_air_temp_sensor", "fuel_pressure", "fuel_injector", "fuel_pump_relay", "exhaust_leak",
            "front_oxygen_sensor", "rear_oxygen_sensor", "catalyst", "coolant_temp_sensor", "thermostat", "cooling_system", "throttle_body", "idle_air_control",
            "throttle_position_sensor", "spark_plugs", "ignition_coil", "engine_mechanical", "engine_oil", "valve_timing", "timing_chain", "crank_sensor", "cam_sensor",
            "knock_sensor", "egr_valve", "egr_sensor", "purge_valve", "vent_valve", "evap_leak", "fuel_cap", "tank_pressure_sensor", "wiring", "computer",
            "brake_light_switch", "transmission_fluid", "transmission_solenoid", "valve_body", "torque_converter", "transmission_speed_sensor", "transmission_internal", "other",
        )
        val declared = listOf(
            ToolParameter("code", ParameterType.Text, "The trouble code the repair was for, such as P0171."),
            ToolParameter("kind", ParameterType.OneOf(kinds), "What the repair fixed or replaced, or other."),
        )
        assertEquals(declared, OttoTool.LinkFix.parameters(Units.UsCustomary))
    }
}
