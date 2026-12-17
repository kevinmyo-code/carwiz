package app.otto.garage.playbook

import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import kotlin.test.Test
import kotlin.test.assertEquals

class OxygenSensorCheckTest {
    private val front = OxygenSensorCheck(bank = 1, sensor = 1)
    private val rear = OxygenSensorCheck(bank = 1, sensor = 2)

    private fun hold(volts: (Int) -> Double, pid: LivePid, layout: OxygenSensorLayout = OxygenSensorLayout.TwoBanksOfFour, seconds: Int = 30) =
        Drive(layout).hold(seconds, rpm = 2_400.0) { mapOf(pid to volts(it)) }.live()

    private fun finding(test: OxygenSensorCheck, pid: LivePid, volts: (Int) -> Double): Finding =
        (test.result(hold(volts, pid), MisfireCounts.NotRead) as LiveTestResult.Verdict).findings.single().finding

    @Test
    fun aFrontSensorThatNeverReachesTheMidpointReadsLean() {
        assertEquals(UpstreamFinding.StuckLean, finding(front, LivePid.OxygenSensor1) { 0.08 + (it % 3) * 0.05 })
    }

    @Test
    fun aFrontSensorThatNeverDropsBelowTheMidpointReadsRich() {
        assertEquals(UpstreamFinding.StuckRich, finding(front, LivePid.OxygenSensor1) { 0.7 + (it % 2) * 0.1 })
    }

    @Test
    fun aFrontSensorThatHoversAroundTheMidpointIsNotSwitching() {
        assertEquals(UpstreamFinding.NotSwitching, finding(front, LivePid.OxygenSensor1) { 0.4 + (it % 2) * 0.1 })
    }

    @Test
    fun aFrontSensorThatSwingsIsSwitching() {
        assertEquals(UpstreamFinding.Switching, finding(front, LivePid.OxygenSensor1) { if (it % 2 == 0) 0.15 else 0.8 })
    }

    @Test
    fun aRearSensorFlatNearZeroIsFlatLowAndASteadyOneIsActive() {
        assertEquals(DownstreamFinding.FlatLow, finding(rear, LivePid.OxygenSensor2) { 0.05 })
        assertEquals(DownstreamFinding.Active, finding(rear, LivePid.OxygenSensor2) { 0.62 + (it % 3) * 0.02 })
        assertEquals(DownstreamFinding.FlatHigh, finding(rear, LivePid.OxygenSensor2) { 0.95 })
    }

    @Test
    fun aSensorTheCarDoesNotReportAsNarrowbandCannotRunAndSaysWhich() {
        val live = hold({ 0.5 }, LivePid.OxygenSensor2)
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.SensorNotNarrowband(1, 1)), front.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun anUnknownLayoutCannotTellWhichSensorIsWhich() {
        val live = hold({ 0.5 }, LivePid.OxygenSensor1, layout = OxygenSensorLayout.Unknown)
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.SensorLayoutUnknown), front.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun eachSensorCodeChecksTheSensorItNamesAndHeaterCodesHaveNoTest() {
        val expected = mapOf(
            "P0131" to OxygenSensorCheck(1, 1), "P0133" to OxygenSensorCheck(1, 1), "P0138" to OxygenSensorCheck(1, 2),
            "P0144" to OxygenSensorCheck(1, 3), "P0151" to OxygenSensorCheck(2, 1), "P0160" to OxygenSensorCheck(2, 2),
            "P0166" to OxygenSensorCheck(2, 3), "P0135" to null, "P0141" to null, "P0167" to null,
        )
        expected.forEach { (code, test) -> assertEquals(test, Playbooks.of(DtcCode.parse(code)!!)?.test, code) }
        assertEquals(36, (130..167).filter { it !in 148..149 }.count { Playbooks.of(DtcCode.parse("P0$it")!!) != null })
    }
}
