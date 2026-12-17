package app.otto.garage.playbook

import app.otto.garage.CallLive
import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.OxygenSensorLayout
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalystTest {
    private val switching: (Int) -> Double = { second -> if (second % 2 == 0) 0.1 else 0.8 }

    private val dithering: (Int) -> Double = { second -> if (second % 2 == 0) 0.97 else 1.03 }

    private fun wideband(front: (Int) -> Double, rear: (Int) -> Double): CallLive =
        Drive(OxygenSensorLayout.TwoBanksOfFour)
            .hold(30, rpm = 2_400.0) { mapOf(LivePid.WidebandSensor1 to front(it), LivePid.OxygenSensor2 to rear(it)) }
            .live()

    private fun steady(front: (Int) -> Double, rear: (Int) -> Double, speed: Double = 0.0, seconds: Int = 30): CallLive =
        Drive(OxygenSensorLayout.TwoBanksOfFour)
            .hold(seconds, rpm = 2_400.0, speed = speed) { mapOf(LivePid.OxygenSensor1 to front(it), LivePid.OxygenSensor2 to rear(it)) }
            .live()

    private fun findings(live: CallLive): List<Pair<Int?, Finding>> =
        (Catalyst.result(live, MisfireCounts.NotRead) as LiveTestResult.Verdict).findings.map { it.bank to it.finding }

    @Test
    fun aSteadyRearSensorBehindASwitchingFrontOneMeansTheCatalystIsStoringOxygen() {
        val result = Catalyst.result(steady(front = switching, rear = { 0.65 + (it % 3) * 0.02 }), MisfireCounts.NotRead)
        val expected = BankFinding(
            1,
            CatalystFinding.Storing,
            listOf(
                Measure("front oxygen sensor swing", 0.7, LiveUnit.Volts),
                Measure("rear oxygen sensor swing", 0.04, LiveUnit.Volts),
                Measure("front sensor crossings of 0.45 V", 29.0, null),
                Measure("rear sensor crossings of 0.45 V", 0.0, null),
            ),
        )
        assertEquals(LiveTestResult.Verdict(listOf(expected)), result.roundedToMillivolts())
    }

    @Test
    fun aRearSensorThatFollowsTheFrontMeansTheCatalystIsWorn() {
        assertEquals(listOf(1 to CatalystFinding.Worn), findings(steady(front = switching, rear = { switching(it) - 0.05 })))
    }

    @Test
    fun aLazyFrontSensorCannotJudgeTheCatalyst() {
        assertEquals(listOf(1 to CatalystFinding.FrontLazy), findings(steady(front = { 0.42 + (it % 2) * 0.06 }, rear = { 0.7 })))
    }

    @Test
    fun aRearSensorBetweenSteadyAndFollowingIsBorderline() {
        assertEquals(listOf(1 to CatalystFinding.Borderline), findings(steady(front = switching, rear = { if (it % 2 == 0) 0.5 else 0.85 })))
    }

    @Test
    fun aSteadyCruiseCountsAsTheSteadyStep() {
        assertEquals(listOf(1 to CatalystFinding.Storing), findings(steady(front = switching, rear = { 0.7 }, speed = 90.0)))
    }

    @Test
    fun fewerThanTwentySteadySecondsSaysTheSteadyStepIsLeft() {
        assertEquals(LiveTestResult.StepsMissing(listOf(Catalyst.STEADY)), Catalyst.result(steady(front = switching, rear = { 0.7 }, seconds = 12), MisfireCounts.NotRead))
    }

    @Test
    fun anUnknownSensorLayoutCannotRun() {
        val live = Drive(OxygenSensorLayout.Unknown).hold(30, rpm = 2_400.0) { mapOf(LivePid.OxygenSensor1 to switching(it), LivePid.OxygenSensor2 to 0.7) }.live()
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.SensorLayoutUnknown), Catalyst.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun aCarWithoutAFrontSensorCannotRun() {
        val live = Drive(OxygenSensorLayout.TwoBanksOfFour).hold(30, rpm = 2_400.0) { mapOf(LivePid.OxygenSensor2 to 0.7) }.live()
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.NoOxygenSensorPair), Catalyst.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun aCarWithoutARearNarrowbandSensorCannotRun() {
        val live = Drive(OxygenSensorLayout.TwoBanksOfFour).hold(30, rpm = 2_400.0) { mapOf(LivePid.WidebandSensor1 to dithering(it)) }.live()
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.NoOxygenSensorPair), Catalyst.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun aSteadyRearSensorBehindADitheringWidebandFrontMeansTheCatalystIsStoringOxygen() {
        val result = Catalyst.result(wideband(front = dithering, rear = { 0.65 + (it % 3) * 0.02 }), MisfireCounts.NotRead)
        val expected = BankFinding(
            1,
            CatalystFinding.Storing,
            listOf(
                Measure("front wideband sensor lambda swing", 0.06, LiveUnit.Lambda),
                Measure("rear oxygen sensor swing", 0.04, LiveUnit.Volts),
                Measure("rear sensor crossings of 0.45 V", 0.0, null),
            ),
        )
        assertEquals(LiveTestResult.Verdict(listOf(expected)), result.roundedToMillivolts())
    }

    @Test
    fun aRearSensorThatSwingsBehindAWidebandFrontMeansTheCatalystIsWorn() {
        assertEquals(listOf(1 to CatalystFinding.Worn), findings(wideband(front = dithering, rear = switching)))
    }

    @Test
    fun aRearSensorThatMovesSomeBehindAWidebandFrontIsBorderline() {
        assertEquals(listOf(1 to CatalystFinding.Borderline), findings(wideband(front = dithering, rear = { if (it % 2 == 0) 0.5 else 0.85 })))
    }

    @Test
    fun aWidebandFrontThatHoldsStillCannotJudgeTheCatalyst() {
        assertEquals(listOf(1 to CatalystFinding.FrontSteady), findings(wideband(front = { 1.0 + (it % 2) * 0.005 }, rear = { 0.7 })))
    }

    @Test
    fun theWidebandCurrentPidServesAsTheFrontSensorToo() {
        val live = Drive(OxygenSensorLayout.TwoBanksOfFour).hold(30, rpm = 2_400.0) {
            mapOf(LivePid.WidebandCurrentSensor1 to dithering(it), LivePid.OxygenSensor2 to 0.7)
        }.live()
        assertEquals(listOf(1 to CatalystFinding.Storing), findings(live))
    }

    @Test
    fun aWidebandFrontIsJudgedByLambdaEvenWhenTheCarAlsoReportsItsVoltage() {
        val live = Drive(OxygenSensorLayout.TwoBanksOfFour).hold(30, rpm = 2_400.0) {
            mapOf(LivePid.OxygenSensor1 to 0.45, LivePid.WidebandSensor1 to dithering(it), LivePid.OxygenSensor2 to 0.7)
        }.live()
        assertEquals(listOf(1 to CatalystFinding.Storing), findings(live))
    }

    @Test
    fun eachBankIsJudgedFromItsOwnSensorsInTheCarsLayout() {
        val live = Drive(OxygenSensorLayout.FourBanksOfTwo).hold(30, rpm = 2_000.0) {
            mapOf(
                LivePid.OxygenSensor1 to switching(it),
                LivePid.OxygenSensor2 to 0.7,
                LivePid.OxygenSensor3 to switching(it),
                LivePid.OxygenSensor4 to switching(it),
            )
        }.live()
        assertEquals(listOf(1 to CatalystFinding.Storing, 2 to CatalystFinding.Worn), findings(live))
    }

    private fun LiveTestResult.roundedToMillivolts(): LiveTestResult = when (this) {
        is LiveTestResult.Verdict -> copy(findings = findings.map { finding -> finding.copy(measured = finding.measured.map { it.copy(value = round(it.value * 1000) / 1000) }) })
        else -> this
    }
}
