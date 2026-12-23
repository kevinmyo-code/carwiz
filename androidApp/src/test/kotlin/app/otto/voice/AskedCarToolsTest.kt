package app.otto.voice

import app.otto.cartools.GarageCarTools
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.model.Units
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.MonitorId
import app.otto.obd.MonitorTest
import app.otto.obd.MonitorTests
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.obd.TestId
import app.otto.obd.TestScale
import app.otto.obd.TestUnit
import app.otto.obd.TestVerdict
import app.otto.voice.demo.NoOwnCars
import app.otto.voicetest.checkup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class AskedCarToolsTest {
    private val readFrame = ModelEvent.ToolCall("read_freeze_frame", emptyMap())
    private val readTests = ModelEvent.ToolCall("read_monitor_tests", emptyMap())
    private val asked = mutableListOf<Duration>()

    private fun tools(
        frame: CallRead<FreezeFrame> = CallRead.NoAdapter,
        tests: CallRead<MonitorTests> = CallRead.NoAdapter,
        units: Units = Units.UsCustomary,
    ) = GarageCarTools(
        { CarSnapshot.NoCar },
        { AdapterSeen.Never },
        MutableStateFlow(CallLive.Off),
        NoDetailsBook,
        NoMaintenance,
        NoAdapterSetup,
        NoPortLocations,
        { units },
        TimeSource.Monotonic,
        frame = { within -> frame.also { asked += within } },
        tests = { within, _ -> tests.also { asked += within } },
        now = { Instant.DISTANT_PAST },
        { TimeZone.UTC },
        ownCar = { null },
        clearing = NoCodeClears,
        history = NoDriveHistory,
        ownCars = NoOwnCars,
        checkup = checkup(),
    )

    private val frame = FreezeFrame.Stored(
        code = DtcCode.parse("P0301")!!,
        values = mapOf(
            LivePid.VehicleSpeed to Reading.Read(50.0),
            LivePid.CoolantTemperature to Reading.Read(83.0),
            LivePid.EngineSpeed to Reading.NotRead.NoData,
        ),
        oxygenSensors = OxygenSensorLayout.Unknown,
    )

    @Test
    fun theFreezeFrameReachesOttoInThePhonesUnitsWithItsCodeAndWhatItDoesNotHold() = runTest {
        val answer = tools(CallRead.Done(Reading.Read(frame))).run(readFrame, KnownIssues(NoKnowledge)).told
        val lines = answer.lines()
        assertTrue(lines[0].startsWith("Freeze frame saved when P0301 set ("), answer)
        assertEquals("- engine speed: not read (the car's computer did not answer that request; it may not support it)", lines[1])
        assertEquals("- vehicle speed: 31 mph", lines[2])
        assertEquals("- coolant temperature: 181 °F", lines[3])
        assertTrue(lines[4].startsWith("Not in this freeze frame: engine load, "), answer)
        assertTrue("coolant temperature," !in lines[4], answer)
    }

    @Test
    fun theFreezeFrameGivesTheFuelTrimsWithTheirSign() = runTest {
        val trims = frame.copy(values = mapOf(LivePid.ShortTermFuelTrimBank1 to Reading.Read(-3.125), LivePid.LongTermFuelTrimBank1 to Reading.Read(10.15625)))
        val answer = tools(CallRead.Done(Reading.Read(trims))).run(readFrame, KnownIssues(NoKnowledge)).told
        assertTrue("- short term fuel trim bank 1: -3.1 %" in answer, answer)
        assertTrue("- long term fuel trim bank 1: +10.2 %" in answer, answer)
    }

    @Test
    fun aMetricPhoneHearsTheFreezeFrameInCelsiusAndKilometresPerHour() = runTest {
        val answer = tools(CallRead.Done(Reading.Read(frame)), units = Units.Metric).run(readFrame, KnownIssues(NoKnowledge)).told
        assertTrue("- coolant temperature: 83 °C" in answer, answer)
        assertTrue("- vehicle speed: 50 km/h" in answer, answer)
    }

    @Test
    fun eachReasonANeededReadFailedIsSaidPlainly() = runTest {
        val reasons = mapOf(
            CallRead.NoAdapter to "the adapter is not connected",
            CallRead.LinkLost to "the adapter link dropped during the read",
            CallRead.InProgress to "the car has not finished answering, and the engine may be off",
            CallRead.Done(Reading.NotRead.NoData) to "the car's computer did not answer that request; it may not support it",
        )
        reasons.forEach { (outcome, reason) ->
            assertEquals("The freeze frame was not read: $reason.", tools(frame = outcome).run(readFrame, KnownIssues(NoKnowledge)).told)
            assertEquals("Monitor test results were not read: $reason.", tools(tests = outcome).run(readTests, KnownIssues(NoKnowledge)).told)
        }
    }

    @Test
    fun eachReadMustEndBeforeTheToolDeadline() = runTest {
        tools().run(readFrame, KnownIssues(NoKnowledge)).told
        tools().run(readTests, KnownIssues(NoKnowledge)).told
        assertEquals(2, asked.size)
        assertTrue(asked.all { it < TOOL_TIMEOUT_MS.milliseconds }, "$asked")
    }

    @Test
    fun monitorTestsReachOttoWithMisfiresPerCylinderSystemTestsAndWhatWasNotRead() = runTest {
        val catalyst = MonitorTest(MonitorId(0x21), TestId(0x91), TestScale.Known(0x20, TestUnit.Fixed("")), 0.25, null, 0.7, TestVerdict.PassedWithMargin)
        val results = MonitorTests.Results(
            mapOf(
                MonitorId(0x21) to Reading.Read(listOf(catalyst)),
                MonitorId(0xA1) to Reading.Read(listOf(misfire(0xA1, 0x0C, 14.0))),
                MonitorId(0xA2) to Reading.Read(listOf(misfire(0xA2, 0x0C, 0.0))),
                MonitorId(0xA4) to Reading.Read(listOf(misfire(0xA4, 0x0C, 14.0))),
                MonitorId(0xA5) to Reading.NotRead.NoData,
            ),
        )
        assertEquals(listOf(CylinderMisfires(1, 0, null), CylinderMisfires(3, 14, null)), results.misfires)
        val answer = tools(tests = CallRead.Done(Reading.Read(results))).run(readTests, KnownIssues(NoKnowledge)).told
        assertTrue("Misfire count this drive cycle: cylinder 3 14, the others 0." in answer, answer)
        assertTrue("- catalyst monitor bank 1, maker-defined test 91: passed with margin (value 0.25, upper limit 0.7)" in answer, answer)
        assertTrue("Not read: misfire monitor cylinder 4 (the car's computer did not answer that request; it may not support it)." in answer, answer)
        assertTrue("misfire monitor cylinder 3" !in answer, answer)
        assertTrue("All cylinders together: 14 misfires this drive cycle." in answer, answer)
        assertTrue("misfire monitor, all cylinders" !in answer, answer)
    }

    @Test
    fun aTemperatureTestReachesOttoInThePhonesUnits() = runTest {
        val heater = MonitorTest(MonitorId(0x61), TestId(0x91), TestScale.Known(0x96, TestUnit.Shown(LiveUnit.Temperature)), 90.0, null, 100.0, TestVerdict.PassedWithMargin)
        val read = CallRead.Done(Reading.Read(MonitorTests.Results(mapOf(MonitorId(0x61) to Reading.Read(listOf(heater))))))
        assertTrue("passed with margin (value 194 °F, upper limit 212 °F)" in tools(tests = read, units = Units.UsCustomary).run(readTests, KnownIssues(NoKnowledge)).told)
        assertTrue("passed with margin (value 90 °C, upper limit 100 °C)" in tools(tests = read, units = Units.Imperial).run(readTests, KnownIssues(NoKnowledge)).told)
    }

    @Test
    fun anUnknownUnitReachesOttoAsUnknown() = runTest {
        val raw = MonitorTest(MonitorId(0x01), TestId(0x85), TestScale.Unknown(0x70), 16.0, 5.0, 32.0, TestVerdict.PassedWithMargin)
        val answer = tools(tests = CallRead.Done(Reading.Read(MonitorTests.Results(mapOf(MonitorId(0x01) to Reading.Read(listOf(raw))))))).run(readTests, KnownIssues(NoKnowledge)).told
        assertTrue("raw value 16, lower limit 5, upper limit 32, unit unknown" in answer, answer)
    }

    @Test
    fun anOlderProtocolAndNoMonitorsAreToldApart() = runTest {
        assertTrue(tools(tests = CallRead.Done(Reading.Read(MonitorTests.OlderProtocol))).run(readTests, KnownIssues(NoKnowledge)).told.contains("older OBD protocol"))
        assertEquals("The car reports no monitor test results.", tools(tests = CallRead.Done(Reading.Read(MonitorTests.NoneSupported))).run(readTests, KnownIssues(NoKnowledge)).told)
    }

    private fun misfire(monitor: Int, test: Int, count: Double) =
        MonitorTest(MonitorId(monitor), TestId(test), TestScale.Known(0x24, TestUnit.Fixed("counts")), count, null, null, TestVerdict.PassedWithNoLimit)
}
