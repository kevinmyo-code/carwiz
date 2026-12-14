package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class MonitorTestsToolTest {
    private val readTests = ModelEvent.ToolCall("read_monitor_tests", emptyMap())

    private suspend fun answer(results: TestResults) = OttoTool.answer(readTests, toolPorts(FakeCarReadings(tests = results)), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    private fun reported(
        misfires: List<CylinderCount> = emptyList(),
        tests: List<TestResult> = emptyList(),
        notRead: List<String> = emptyList(),
        total: MisfireTotal? = null,
    ) = TestResults.Reported(misfires, total, tests, notRead)

    private val catalyst = TestResult("catalyst monitor bank 1", "maker-defined test 91", "", 0.25, null, 0.7, TestOutcome.PassedWithMargin)

    @Test
    fun misfireCountsNameTheCylinderThatMisfiresAndSayTheOthersAreZero() = runTest {
        val misfires = listOf(CylinderCount(1, 0, 0), CylinderCount(2, 0, 0), CylinderCount(3, 14, 5), CylinderCount(4, 0, 0))
        val answer = answer(reported(misfires))
        assertTrue("Misfire count this drive cycle: cylinder 3 14, the others 0." in answer, answer)
        assertTrue("Average misfire count over the last ten drive cycles: cylinder 3 5, the others 0." in answer, answer)
    }

    @Test
    fun theMisfireTotalForAllCylindersIsSaidWithoutAVerdict() = runTest {
        val answer = answer(reported(total = MisfireTotal(thisDrive = 14, lastTenAverage = 3)))
        assertTrue("All cylinders together: 14 misfires this drive cycle, an average of 3 over the last ten." in answer, answer)
        assertTrue("passed" !in answer && "zeros" !in answer, answer)
    }

    @Test
    fun aTestThatPassedWithNoLimitSaysPassed() = runTest {
        val open = TestResult("EGR monitor bank 1", "maker-defined test 81", "counts", 0.0, null, null, TestOutcome.PassedWithNoLimit)
        assertTrue("- EGR monitor bank 1, maker-defined test 81: passed (value 0 counts)" in answer(reported(tests = listOf(open))))
    }

    @Test
    fun noMisfiresOnAnyCylinderIsSaidOnce() = runTest {
        val answer = answer(reported(listOf(CylinderCount(1, 0, null), CylinderCount(2, 0, null))))
        assertTrue("Misfire count this drive cycle: 0 on each of cylinders 1 to 2." in answer, answer)
        assertTrue("Average misfire" !in answer, answer)
    }

    @Test
    fun aTestThatPassedEasilyIsPassedWithMargin() = runTest {
        assertTrue("- catalyst monitor bank 1, maker-defined test 91: passed with margin (value 0.25, upper limit 0.7)" in answer(reported(tests = listOf(catalyst))))
    }

    @Test
    fun aTestThatBarelyPassedIsCloseToItsLimit() = runTest {
        val near = TestResult("oxygen sensor monitor bank 1 sensor 1", "rich to lean sensor threshold voltage", "mV", 480.0, null, 488.0, TestOutcome.PassedCloseToLimit)
        assertTrue("- oxygen sensor monitor bank 1 sensor 1, rich to lean sensor threshold voltage: passed, close to its limit (value 480 mV, upper limit 488 mV)" in answer(reported(tests = listOf(near))))
    }

    @Test
    fun aFailedTestSaysFailedWithItsLimits() = runTest {
        val leak = TestResult("EVAP leak monitor, 0.020 inch leak", "maker-defined test 80", "counts", 12.0, 2.0, 10.0, TestOutcome.Failed)
        assertTrue("- EVAP leak monitor, 0.020 inch leak, maker-defined test 80: failed (value 12 counts, lower limit 2 counts, upper limit 10 counts)" in answer(reported(tests = listOf(leak))))
    }

    @Test
    fun aTestOfAllZerosMayNotHaveRunYet() = runTest {
        val idle = TestResult("EGR monitor bank 1", "maker-defined test 81", "kPa", 0.0, null, 0.0, TestOutcome.NotRunYet)
        assertTrue("- EGR monitor bank 1, maker-defined test 81: reported all zeros, which often means it has not run since the codes were cleared" in answer(reported(tests = listOf(idle))))
    }

    @Test
    fun aTestInAnUnknownUnitGivesTheRawValue() = runTest {
        val raw = TestResult("oxygen sensor monitor bank 1 sensor 1", "maker-defined test 85", null, 16.0, 5.0, 32.0, TestOutcome.PassedWithMargin)
        assertTrue("- oxygen sensor monitor bank 1 sensor 1, maker-defined test 85: passed with margin (raw value 16, lower limit 5, upper limit 32, unit unknown)" in answer(reported(tests = listOf(raw))))
    }

    @Test
    fun theAnswerNamesWhatWasNotReadAndHedges() = runTest {
        val answer = answer(reported(tests = listOf(catalyst), notRead = listOf("misfire monitor cylinder 4 (no data)")))
        assertTrue(answer.startsWith("Monitor test results, read when the call started:"), answer)
        assertTrue("Not read: misfire monitor cylinder 4 (no data)." in answer, answer)
        assertTrue(answer.endsWith("A test near or past its limit shows where to look. It does not prove that a part has failed."), answer)
    }

    @Test
    fun anOlderProtocolNoResultsAndAFailedReadAreEachSaidPlainly() = runTest {
        assertEquals(
            "This car uses an older OBD protocol, where monitor test results are maker-specific, so they cannot be read.",
            answer(TestResults.OlderProtocol),
        )
        assertEquals("The car reports no monitor test results.", answer(TestResults.NoneReported))
        assertEquals("Monitor test results were not read: the car did not answer in time.", answer(TestResults.Unavailable("the car did not answer in time")))
    }

    @Test
    fun valuesAreGivenWithPlainPrecision() {
        assertEquals(listOf("0.25", "480", "12.5", "0.004", "-10"), listOf(0.25, 480.04, 12.5, 0.00390625, -10.0).map(::plain))
    }
}
