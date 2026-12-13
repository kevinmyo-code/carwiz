package app.otto.obd

import app.otto.model.Units
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class MonitorTestsReadTest {
    private val ranges = mapOf(
        "0600" to "460080000001",
        "0620" to "462080000001",
        "0640" to "464000000001",
        "0660" to "466000000001",
        "0680" to "468000000001",
        "06A0" to "46A0F8000000",
    )
    private val oxygenSensor = "0601" to "4601010A0BB800000FA0" + "018570001000050020"
    private val catalyst = "0621" to "462191200040000000B3"
    private val allCylinders = "06A1" to "46A10B24000000000000" + "A10C24000E0000FFFF"
    private val cylinder1 = "06A2" to "46A20B24000000000000" + "A20C24000000000000"
    private val cylinder2 = "06A3" to "46A30B24000000000000" + "A30C24000000000000"
    private val cylinder3 = "06A4" to "46A40B24000500000000" + "A40C24000E00000000"
    private val cylinder4 = "06A5" to "NO DATA"
    private val car = obdLinkCx + ranges + oxygenSensor + catalyst + allCylinders + cylinder1 + cylinder2 + cylinder3 + cylinder4

    private suspend fun TestScope.tests(replies: Map<String, String>): Pair<Reading<MonitorTests>, List<String>> {
        val adapter = FakeAdapter(backgroundScope, replies)
        val tests = adapter.openAdapter { start -> (start as AdapterStart.Open).adapter.monitorTests() }
        return tests to adapter.sent
    }

    private suspend fun TestScope.results(replies: Map<String, String> = car): MonitorTests.Results {
        val read = assertIs<Reading.Read<MonitorTests>>(tests(replies).first)
        return assertIs<MonitorTests.Results>(read.value)
    }

    private fun MonitorTests.Results.testsOf(monitor: Int): List<MonitorTest> =
        assertIs<Reading.Read<List<MonitorTest>>>(results.getValue(MonitorId(monitor))).value

    @Test
    fun eachMonitorTheCarSupportsIsReadAndNoOtherIsAsked() = runTest {
        val (read, sent) = tests(car)
        val results = assertIs<MonitorTests.Results>(assertIs<Reading.Read<MonitorTests>>(read).value)
        assertEquals(listOf(0x01, 0x21, 0xA1, 0xA2, 0xA3, 0xA4, 0xA5).map(::MonitorId).toSet(), results.results.keys)
        assertTrue("0602" !in sent)
        assertTrue("06C0" !in sent)
    }

    @Test
    fun aResultIsDecodedWithItsStandardUnitAndScaling() = runTest {
        val threshold = results().testsOf(0x01).first()
        assertEquals(TestId(0x01), threshold.test)
        assertEquals(TestScale.Known(0x0A, TestUnit.Fixed("mV")), threshold.scale)
        assertEquals(366.0, threshold.value, 1e-6)
        assertEquals(488.0, threshold.highest!!, 1e-6)
        assertEquals(TestVerdict.PassedWithMargin, threshold.verdict)
    }

    @Test
    fun aLimitAtTheEndOfItsScaleIsNoLimit() = runTest {
        val catalyst = results().testsOf(0x21).single()
        assertNull(catalyst.lowest)
        assertEquals(0.25, catalyst.value, 1e-6)
        assertEquals(0.69921875, catalyst.highest!!, 1e-6)
    }

    @Test
    fun anUnknownScalingKeepsTheRawValuesAndSaysItsUnitIsUnknown() = runTest {
        val makerTest = results().testsOf(0x01)[1]
        assertEquals(TestScale.Unknown(0x70), makerTest.scale)
        assertEquals(16.0, makerTest.value)
        assertEquals(5.0, makerTest.lowest)
        assertEquals(32.0, makerTest.highest)
    }

    @Test
    fun aValuePastItsLimitFails() = runTest {
        val failing = car + ("0621" to "462191200100000000B3")
        assertEquals(TestVerdict.Failed, results(failing).testsOf(0x21).single().verdict)
    }

    @Test
    fun aSignedScalingDecodesANegativeValue() = runTest {
        val cold = car + ("0621" to "4621F196FF9CFC18012C")
        val test = results(cold).testsOf(0x21).single()
        assertEquals(TestScale.Known(0x96, TestUnit.Shown(LiveUnit.Temperature)), test.scale)
        assertEquals(-10.0, test.value, 1e-6)
        assertEquals(-100.0, test.lowest!!, 1e-6)
        assertEquals(30.0, test.highest!!, 1e-6)
    }

    @Test
    fun aTemperatureTestIsShownInThePhonesUnits() = runTest {
        val cold = results(car + ("0621" to "4621F196FF9CFC18012C")).testsOf(0x21).single()
        assertEquals(ShownTest("°F", 14.0, -148.0, 86.0), cold.shownIn(Units.UsCustomary).rounded())
        assertEquals(ShownTest("°C", -10.0, -100.0, 30.0), cold.shownIn(Units.Imperial).rounded())
    }

    @Test
    fun aSpeedOrDistanceTestIsShownInThePhonesUnitsAndOtherUnitsStayAsTheyAre() = runTest {
        val speed = results(car + ("0621" to "4621F10900640000FFFF")).testsOf(0x21).single()
        assertEquals(ShownTest("mph", 62.0, null, null), speed.shownIn(Units.UsCustomary).rounded())
        assertEquals(ShownTest("km/h", 100.0, null, null), speed.shownIn(Units.Metric).rounded())
        val distance = results(car + ("0621" to "4621F125006400000064")).testsOf(0x21).single()
        assertEquals(ShownTest("mi", 62.0, null, 62.0), distance.shownIn(Units.UsCustomary).rounded())
        val volts = results().testsOf(0x01).first()
        assertEquals(ShownTest("mV", 366.0, null, 488.0), volts.shownIn(Units.UsCustomary).rounded())
    }

    @Test
    fun aTestInAnUnknownUnitIsShownRawWithNoUnit() = runTest {
        assertEquals(ShownTest(null, 16.0, 5.0, 32.0), results().testsOf(0x01)[1].shownIn(Units.UsCustomary))
    }

    private fun ShownTest.rounded() = ShownTest(unit, round(value), lowest?.let(::round), highest?.let(::round))

    @Test
    fun misfireCountsArePerCylinderAndACylinderNotReadStaysAFailure() = runTest {
        val results = results()
        assertEquals(
            listOf(
                CylinderMisfires(1, thisDrive = 0, lastTenAverage = 0),
                CylinderMisfires(2, thisDrive = 0, lastTenAverage = 0),
                CylinderMisfires(3, thisDrive = 14, lastTenAverage = 5),
            ),
            results.misfires,
        )
        assertEquals(Reading.NotRead.NoData, results.results[MonitorId(0xA5)])
    }

    @Test
    fun aTestJustInsideItsLimitIsCloseAndOneWellInsideHasMargin() = runTest {
        val close = car + ("0621" to "4621912000B0000000B3")
        assertEquals(TestVerdict.PassedCloseToLimit, results(close).testsOf(0x21).single().verdict)
        assertEquals(TestVerdict.PassedWithMargin, results().testsOf(0x21).single().verdict)
    }

    @Test
    fun theVerdictIsJudgedInSaeUnitsSoItDoesNotChangeWithThePhonesUnits() = runTest {
        val warm = results(car + ("0621" to "4621F196037A800003E8")).testsOf(0x21).single()
        assertEquals(TestVerdict.PassedWithMargin, warm.verdict)
        assertEquals("°F", warm.shownIn(Units.UsCustomary).unit)
    }

    @Test
    fun aTestWhoseRawWordsAreAllZeroHasNotRunWhateverItsScale() = runTest {
        val signed = results(car + ("0621" to "4621F196000000000000")).testsOf(0x21).single()
        assertEquals(TestVerdict.NotRunYet, signed.verdict)
        val unsigned = results(car + ("0621" to "46219120000000000000")).testsOf(0x21).single()
        assertEquals(TestVerdict.NotRunYet, unsigned.verdict)
    }

    @Test
    fun aZeroWithLimitsAtTheEndsOfItsScaleHasRunAndPassed() = runTest {
        val open = results(car + ("0621" to "4621912400000000FFFF")).testsOf(0x21).single()
        assertEquals(TestVerdict.PassedWithNoLimit, open.verdict)
    }

    @Test
    fun theMisfireCountForAllCylindersIsItsOwnTotalNotATestVerdict() = runTest {
        val results = results()
        assertEquals(MisfireTotal(thisDrive = 14, lastTenAverage = 0), results.misfireTotal)
        assertTrue(results.systemTests.none { it.monitor.id in 0xA1..0xAD })
    }

    @Test
    fun theSystemTestsLeaveOutThePerCylinderMisfireCountsAndKeepTheirOrder() = runTest {
        val results = results()
        assertEquals(listOf(0x01, 0x01, 0x21), results.systemTests.map { it.monitor.id })
    }

    @Test
    fun monitorsAndTestsAreNamedInPlainWords() {
        assertEquals("oxygen sensor monitor bank 1 sensor 1", MonitorId(0x01).label)
        assertEquals("oxygen sensor monitor bank 2 sensor 1", MonitorId(0x05).label)
        assertEquals("catalyst monitor bank 1", MonitorId(0x21).label)
        assertEquals("EGR monitor bank 2", MonitorId(0x32).label)
        assertEquals("EVAP leak monitor, 0.020 inch leak", MonitorId(0x3C).label)
        assertEquals("oxygen sensor heater monitor bank 1 sensor 2", MonitorId(0x42).label)
        assertEquals("misfire monitor, all cylinders", MonitorId(0xA1).label)
        assertEquals("misfire monitor cylinder 3", MonitorId(0xA4).label)
        assertEquals("misfire monitor cylinder 12", MonitorId(0xAD).label)
        assertEquals("monitor ID F1", MonitorId(0xF1).label)
        assertEquals("rich to lean sensor switch time", TestId(0x05).label)
        assertEquals("misfire count for the current or last drive cycle", TestId(0x0C).label)
        assertEquals("maker-defined test 91", TestId(0x91).label)
    }

    @Test
    fun aCarOnAnOlderProtocolIsToldApartWithoutAsking() = runTest {
        val (read, sent) = tests(car + ("ATDPN" to "A3"))
        assertEquals(Reading.Read(MonitorTests.OlderProtocol), read)
        assertTrue("0600" !in sent)
    }

    @Test
    fun aCarThatSupportsNoMonitorIsItsOwnResultNotAnEmptyPass() = runTest {
        assertEquals(Reading.Read(MonitorTests.NoneSupported), tests(car + ("0600" to "460000000000")).first)
    }

    @Test
    fun aSupportRangeTheCarDoesNotAnswerFailsTheWholeRead() = runTest {
        assertEquals(Reading.NotRead.NoData, tests(car + ("0620" to "NO DATA")).first)
    }

    @Test
    fun aSegmentedCanReplyIsJoinedBeforeItsRecordsAreSplit() = runTest {
        val segmented = car + ("06A4" to "013\r0:46A40B24000500\r1:000000A40C2400\r2:0E00000000AAAA")
        assertEquals(CylinderMisfires(3, thisDrive = 14, lastTenAverage = 5), results(segmented).misfires.single { it.cylinder == 3 })
    }

    @Test
    fun unitOBIsVoltsInThousandths() = runTest {
        val volts = results(car + ("0621" to "4621910B0E1000000FA0")).testsOf(0x21).single()
        assertEquals(TestScale.Known(0x0B, TestUnit.Fixed("V")), volts.scale)
        assertEquals(3.6, volts.value, 1e-9)
        assertEquals(4.0, volts.highest!!, 1e-9)
    }

    @Test
    fun aRecordCutShortIsGarbled() = runTest {
        assertEquals(Reading.NotRead.Garbled, results(car + ("0621" to "46219120004000")).results[MonitorId(0x21)])
    }
}
