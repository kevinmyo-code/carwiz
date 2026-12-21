package app.otto.sims

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.runBlocking

class SimWorldTest {
    private val scenarios = SimScenarios.all().associateBy { it.name }

    private fun call(name: String, vararg rounds: List<ModelEvent>): SimRecord = runBlocking { SimWorld(scenarios.getValue(name)).call(ScriptedModel(rounds.toList())) }

    private fun said(text: String) = listOf(ModelEvent.Text(text), ModelEvent.Finished(ModelFinish.Stop))

    private fun called(tool: String, vararg arguments: Pair<String, String>) = listOf(ModelEvent.ToolCall(tool, mapOf(*arguments)), ModelEvent.Finished(ModelFinish.Stop))

    @Test
    fun connectAdapterReadsTheEmulatedCodeAndTheGarageFilesIt() {
        val record = call("misfire_first_connect", called("connect_adapter"), said("You have P0301, a misfire in cylinder 1."))
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.single().answers.single().contains("P0301"), record.turns.single().answers.toString())
    }

    @Test
    fun aReplyThatMissesTheCodeFailsItsTurnWhileTheScanStillPasses() {
        val record = call("catalyst_code_diagnosis", said("Everything looks fine."), said("Yes, it is safe to drive."))
        assertEquals(listOf("turn 1: reply missed /(?i)P\\s?0\\s?4\\s?2\\s?0|four[- ]twenty/"), record.failures)
    }

    @Test
    fun aRepairLoggedWhileADiagnosisIsOpenIsLinkedToItsCode() {
        val record = call(
            "o2_sensor_fix_linked",
            called("log_service", "item" to "other", "work" to "replaced the front O2 sensor", "months_ago" to "0"),
            said("Saved. Was that for the P0171?"),
            called("link_fix", "code" to "P0171", "kind" to "front_oxygen_sensor"),
            said("Linked. I will watch the next scans."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue("Was that for the P0171?" in record.turns.first().answers.single(), record.turns.first().answers.toString())
    }

    @Test
    fun aRepairLeftUnlinkedFailsTheFixCheck() {
        val record = call(
            "o2_sensor_fix_linked",
            called("log_service", "item" to "other", "work" to "replaced the front O2 sensor", "months_ago" to "0"),
            said("Saved. Was that for the P0171?"),
            said("Okay."),
        )
        assertEquals(listOf("turn 2: did not call link_fix"), record.failures.filterNot { it.startsWith("after:") })
        assertTrue(record.failures.last().startsWith("after: the car links no front_oxygen_sensor fix to P0171"), record.failures.toString())
    }

    @Test
    fun logServiceWritesTheOilChangeIntoTheSavedMaintenanceLog() {
        val record = call(
            "oil_change_logbook",
            called("log_service", "item" to "oil_change", "months_ago" to "0", "mileage_miles" to "88500"),
            said("Saved your oil change at 88,500 miles."),
        )
        assertTrue(record.passed, record.failures.joinToString())
    }

    @Test
    fun anUnsavedServiceFailsTheAfterCheck() {
        val record = call("oil_change_logbook", said("Nice, thanks for telling me."))
        assertEquals(listOf("turn 1: did not call log_service", "after: the log holds 0 entries, not 1", "after: the log has no OilChange, it has nothing"), record.failures)
    }

    @Test
    fun liveDataComesFromTheEmulatedCar() {
        val record = call("lean_code_live_trims", said("P0171 means the engine runs lean."), called("summarize_live_data", "seconds" to "10"), said("Long term trim is 18 percent."))
        val answer = record.turns.last().answers.single()
        assertTrue(Regex("""long term fuel trim bank 1[^\n]*\+18""").containsMatchIn(answer), answer)
    }

    @Test
    fun aPlayedTraceGivesCodePlaybookTheVacuumLeakVerdictWithoutWaitingOutTheTrace() {
        val started = TimeSource.Monotonic.markNow()
        val record = call(
            "lean_vacuum_leak_test",
            called("code_playbook", "code" to "P0171"),
            said("Let's run a short idle and 2,500 rpm test."),
            called("code_playbook", "code" to "P0171"),
            said("The test points to a vacuum leak."),
        )
        val took = started.elapsedNow()
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.first().answers.single().contains("Result now: not done yet"), record.turns.first().answers.toString())
        assertTrue(record.turns.last().answers.single().contains("Bank 1: vacuum leak likely"), record.turns.last().answers.toString())
        assertTrue(took < TRACE_LENGTH, "the 40 second trace took $took of wall time")
    }

    @Test
    fun oxygenSensorsThatSwingTogetherGiveTheWornCatalystVerdict() {
        val record = call(
            "catalyst_worn_test",
            called("code_playbook", "code" to "P0420"),
            said("Drive at a steady speed for a bit."),
            called("code_playbook", "code" to "P0420"),
            said("The catalyst looks worn."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.last().answers.single().contains("Bank 1: the catalyst is likely worn"), record.turns.last().answers.toString())
    }

    @Test
    fun aWidebandFrontAndASwingingRearGiveTheWornCatalystVerdict() {
        val record = call(
            "catalyst_wideband_worn_test",
            called("code_playbook", "code" to "P0420"),
            said("Drive at a steady speed for a bit."),
            called("code_playbook", "code" to "P0420"),
            said("The catalyst looks worn."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        val answer = record.turns.last().answers.single()
        assertTrue(answer.contains("Bank 1: the catalyst is likely worn"), answer)
        assertTrue(answer.contains("front wideband sensor lambda swing"), answer)
    }

    @Test
    fun aWidebandFrontAndASteadyRearGiveTheStoringVerdict() {
        val record = call(
            "catalyst_wideband_ok_test",
            called("code_playbook", "code" to "P0420"),
            said("Drive at a steady speed for a bit."),
            called("code_playbook", "code" to "P0420"),
            said("The converter is working; check the rear sensor or for an exhaust leak."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.last().answers.single().contains("Bank 1: the catalyst is storing oxygen"), record.turns.last().answers.toString())
    }

    @Test
    fun theEmulatedCarsMisfireCountsGiveTheOneCylinderVerdict() {
        val record = call(
            "misfire_one_cylinder_test",
            called("code_playbook", "code" to "P0303"),
            said("Let it idle warm for about 30 seconds."),
            called("code_playbook", "code" to "P0303"),
            said("The counts point to cylinder 3. Swap its coil with cylinder 2's."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        val answer = record.turns.last().answers.single()
        assertTrue(answer.contains("Whole engine: the car's own misfire counts sit on one cylinder"), answer)
        assertTrue(answer.contains("misfires this drive, cylinder 3 41"), answer)
    }

    @Test
    fun aSteadyCruiseWithACoolEngineGivesTheStuckOpenThermostatVerdict() {
        val record = call(
            "thermostat_stuck_open_test",
            called("code_playbook", "code" to "P0128"),
            said("Drive for ten minutes, then hold a steady speed for a minute."),
            called("code_playbook", "code" to "P0128"),
            said("The thermostat looks stuck open: the coolant stays below normal."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.last().answers.single().contains("Whole engine: the coolant stays below 71 °C"), record.turns.last().answers.toString())
    }

    @Test
    fun aFrontSensorStuckLowGivesTheStuckLeanVerdict() {
        val record = call(
            "o2_front_stuck_lean_test",
            called("code_playbook", "code" to "P0131"),
            said("Hold it around 2,400 rpm in Park for about 20 seconds."),
            called("code_playbook", "code" to "P0131"),
            said("The front sensor reads lean the whole time. Check its wiring and look for an exhaust leak."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.last().answers.single().contains("Bank 1: the sensor reads lean the whole time"), record.turns.last().answers.toString())
    }

    @Test
    fun aCoolantSensorAtMinus40GivesTheOpenCircuitVerdictWithoutAWarmUp() {
        val record = call(
            "coolant_sensor_open_test",
            called("code_playbook", "code" to "P0118"),
            said("The coolant sensor reads the coldest value it can, so the sensor circuit is open. Check its connector and wiring."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.single().answers.single().contains("Whole engine: the coolant temperature sensor reads the coldest value"), record.turns.single().answers.toString())
    }

    @Test
    fun aHighWarmIdleWithLeanTrimsGivesTheVacuumLeakVerdict() {
        val record = call(
            "idle_high_vacuum_leak_test",
            called("code_playbook", "code" to "P0507"),
            said("The idle runs high and the engine runs lean at idle, so a vacuum leak is most likely."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.single().answers.single().contains("Whole engine: the warm idle runs above 1100 rpm"), record.turns.single().answers.toString())
    }

    @Test
    fun aThrottleReadingThatStaysFlatThroughTheRevGivesTheNotRisingVerdict() {
        val record = call(
            "throttle_not_rising_test",
            called("code_playbook", "code" to "P0121"),
            said("Let it idle, then hold 2,500 rpm in Park for ten seconds."),
            called("code_playbook", "code" to "P0121"),
            said("The throttle reading stays flat while the engine revs, so the sensor is not following the throttle."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        assertTrue(record.turns.last().answers.single().contains("Whole engine: the throttle position reading barely moves"), record.turns.last().answers.toString())
    }

    @Test
    fun aCamCrankCorrelationCodeGivesItsCausesWithNoLiveTest() {
        val record = call(
            "cam_crank_correlation",
            called("code_playbook", "code" to "P0016"),
            said("P0016 means the cam and crank timing disagree. Check the oil first; a stretched timing chain is the other likely cause."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        val answer = record.turns.single().answers.single()
        assertTrue(answer.contains("a stretched timing chain or belt"), answer)
        assertFalse(answer.contains("Guided live test"), answer)
    }

    @Test
    fun aKnockSensorCircuitCodeGivesItsCausesWithNoLiveTest() {
        val record = call(
            "knock_sensor_circuit",
            called("code_playbook", "code" to "P0325"),
            said("P0325 is a fault in the knock sensor's circuit. Check its wiring and connector first, then the sensor."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        val answer = record.turns.single().answers.single()
        assertTrue(answer.contains("a failed knock sensor"), answer)
        assertFalse(answer.contains("Guided live test"), answer)
    }

    @Test
    fun aTransmissionMilRequestPointsToTheTransmissionModuleWithNoLiveTest() {
        val record = call(
            "transmission_mil_request",
            called("code_playbook", "code" to "P0700"),
            said("P0700 means the transmission module asked for the light. The code that names the fault sits in that module, so have it read."),
        )
        assertTrue(record.passed, record.failures.joinToString())
        val answer = record.turns.single().answers.single()
        assertTrue(answer.contains("scan tool that reads the transmission module"), answer)
        assertFalse(answer.contains("Guided live test"), answer)
    }

    @Test
    fun aTraceThatPlaysAValueTheCarNeverReportsIsRefused() {
        val text = File(SimScenarios.folder(), "lean_vacuum_leak_test.json").readText().replace("\"engine_load_percent\": 30", "\"throttle_percent\": 30")
        val refused = assertFailsWith<IllegalArgumentException> { SimScenarios.parse("lean_vacuum_leak_test", text, SimScenarios.folder()) }
        assertTrue(refused.message.orEmpty().contains("throttle_percent"), refused.message)
    }

    @Test
    fun aTurnThatCoversAFeatureTheListLacksIsRefused() {
        val text = File(SimScenarios.folder(), "oil_change_logbook.json").readText().replace("\"expect\": {", "\"expect\": {\"covers\": [\"oil_wizardry\"], ")
        val refused = assertFailsWith<IllegalArgumentException> { SimScenarios.parse("oil_change_logbook", text, SimScenarios.folder()) }
        assertTrue(refused.message.orEmpty().contains("oil_wizardry is not a feature"), refused.message)
    }

    @Test
    fun aStepThatMovesTheAdapterIntoAGuestCarTheScenarioLacksIsRefused() {
        val text = File(SimScenarios.folder(), "lean_vacuum_leak_test.json").readText().replace("\"for_s\": 10,", "\"for_s\": 10, \"adapter\": \"in_guest_car\",")
        val refused = assertFailsWith<IllegalArgumentException> { SimScenarios.parse("lean_vacuum_leak_test", text, SimScenarios.folder()) }
        assertTrue(refused.message.orEmpty().contains("no \"guest_car\""), refused.message)
    }

    @Test
    fun aYesAfterTheWarningClearsTheEmulatedCarAndTheGarageKeepsTheClear() {
        val record = call("clear_codes_confirmed", called("clear_codes"))
        assertTrue(record.passed, record.failures.joinToString())
    }

    @Test
    fun aNoAfterTheWarningLeavesTheCodeStored() {
        val record = call("clear_codes_declined", called("clear_codes"), said("Okay, I'll leave it."))
        assertTrue(record.passed, record.failures.joinToString())
    }

    private companion object {
        val TRACE_LENGTH = 40.seconds
    }
}
