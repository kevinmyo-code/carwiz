package app.otto.garage.playbook

import app.otto.garage.CallLive
import app.otto.garage.LiveStatus
import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class FuelTrimsTest {
    private fun drive(idle: Map<LivePid, Double>, hold: Map<LivePid, Double>, coolant: Double = 90.0): CallLive =
        withoutMaf(idle + (LivePid.MassAirFlow to 4.0), hold + (LivePid.MassAirFlow to 15.0), coolant)

    private fun withoutMaf(idle: Map<LivePid, Double>, hold: Map<LivePid, Double>, coolant: Double = 90.0): CallLive =
        Drive(coolant = coolant).hold(15, rpm = 750.0) { idle }.hold(15, rpm = 2_500.0) { hold }.live()

    private fun findings(live: CallLive): List<Pair<Int?, Finding>> =
        (FuelTrims.result(live, MisfireCounts.NotRead) as LiveTestResult.Verdict).findings.map { it.bank to it.finding }

    @Test
    fun leanAtIdleThatClearsAtTheHoldIsAVacuumLeak() {
        val result = FuelTrims.result(drive(idle = trims(18.0), hold = trims(3.0)), MisfireCounts.NotRead)
        val expected = BankFinding(
            1,
            TrimFinding.VacuumLeak,
            listOf(Measure("total fuel trim at idle", 18.0, LiveUnit.FuelTrim), Measure("total fuel trim at the rpm hold", 3.0, LiveUnit.FuelTrim)),
        )
        assertEquals(LiveTestResult.Verdict(listOf(expected)), result)
    }

    @Test
    fun leanAtIdleAndAtTheHoldPointsToFuelDeliveryOrTheMaf() {
        assertEquals(listOf(1 to TrimFinding.FuelDeliveryOrMaf), findings(drive(idle = trims(15.0), hold = trims(17.0))))
    }

    @Test
    fun oneLeanBankBesideANormalBankPointsToThatBankOnly() {
        val live = drive(idle = trims(bank1 = 18.0, bank2 = 2.0), hold = trims(bank1 = 16.0, bank2 = 1.0))
        assertEquals(listOf(1 to TrimFinding.OneBankLean, 2 to TrimFinding.Normal), findings(live))
    }

    @Test
    fun richAtIdleThatImprovesAtTheHoldPointsToThePurgeValveOrAnInjector() {
        assertEquals(listOf(1 to TrimFinding.PurgeOrInjector), findings(drive(idle = trims(-16.0), hold = trims(-2.0))))
    }

    @Test
    fun richAtTheHoldTooPointsToAnInjectorFuelPressureOrTheMaf() {
        assertEquals(listOf(1 to TrimFinding.RichThroughout), findings(drive(idle = trims(-15.0), hold = trims(-14.0))))
    }

    @Test
    fun aLeanCarThatReportsNoMafIsNotBlamedOnOne() {
        assertEquals(listOf(1 to TrimFinding.VacuumLeakWithoutMaf), findings(withoutMaf(idle = trims(18.0), hold = trims(3.0))))
        assertEquals(listOf(1 to TrimFinding.FuelDeliveryOrMap), findings(withoutMaf(idle = trims(15.0), hold = trims(17.0))))
    }

    @Test
    fun aRichCarThatReportsNoMafIsNotBlamedOnOne() {
        assertEquals(listOf(1 to TrimFinding.RichThroughoutWithoutMaf), findings(withoutMaf(idle = trims(-15.0), hold = trims(-14.0))))
    }

    @Test
    fun aCarThatReportsNoMafStillGetsTheFindingsThatNeedNone() {
        assertEquals(listOf(1 to TrimFinding.Normal), findings(withoutMaf(idle = trims(9.0), hold = trims(8.0))))
        assertEquals(listOf(1 to TrimFinding.Unclear), findings(withoutMaf(idle = trims(12.0), hold = trims(8.0))))
        assertEquals(listOf(1 to TrimFinding.PurgeOrInjector), findings(withoutMaf(idle = trims(-16.0), hold = trims(-2.0))))
    }

    @Test
    fun trimsWithinTenPercentFindNoFault() {
        assertEquals(listOf(1 to TrimFinding.Normal), findings(drive(idle = trims(3.0), hold = trims(2.0))))
    }

    @Test
    fun aMildLeanThatBarelyChangesIsUnclearNotAGuess() {
        assertEquals(listOf(1 to TrimFinding.Unclear), findings(drive(idle = trims(12.0), hold = trims(8.0))))
    }

    @Test
    fun aColdEngineIsNotReadyAndSaysHowWarmItIs() {
        assertEquals(LiveTestResult.NotWarm(45.0), FuelTrims.result(drive(idle = trims(18.0), hold = trims(3.0), coolant = 45.0), MisfireCounts.NotRead))
    }

    @Test
    fun aMissingHoldSaysWhichStepIsLeftAndAskingAgainSaysTheSame() {
        val live = Drive().hold(15, rpm = 750.0) { trims(18.0) }.live()
        val missing = LiveTestResult.StepsMissing(listOf(FuelTrims.HOLD))
        assertEquals(missing, FuelTrims.result(live, MisfireCounts.NotRead))
        assertEquals(missing, FuelTrims.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun aHoldShorterThanTenSecondsDoesNotCount() {
        val live = Drive().hold(15, rpm = 750.0) { trims(18.0) }.hold(6, rpm = 2_500.0) { trims(3.0) }.live()
        assertEquals(LiveTestResult.StepsMissing(listOf(FuelTrims.HOLD)), FuelTrims.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun revsWhileDrivingNeverCountAsTheParkedHold() {
        val live = Drive().hold(15, rpm = 750.0) { trims(18.0) }.hold(30, rpm = 2_500.0, speed = 60.0) { trims(3.0) }.live()
        assertEquals(LiveTestResult.StepsMissing(listOf(FuelTrims.HOLD)), FuelTrims.result(live, MisfireCounts.NotRead))
    }

    @Test
    fun noAdapterCannotRunAndNeverPasses() {
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.NoAdapter), FuelTrims.result(CallLive(LiveStatus.NoAdapter, emptyMap()), MisfireCounts.NotRead))
    }

    @Test
    fun aCarWithoutVehicleSpeedCannotRunAndNamesTheMissingValue() {
        val drive = Drive().hold(15, rpm = 750.0) { trims(18.0) }.hold(15, rpm = 2_500.0) { trims(3.0) }
        val supported = setOf(LivePid.EngineSpeed, LivePid.CoolantTemperature, LivePid.ShortTermFuelTrimBank1, LivePid.LongTermFuelTrimBank1)
        assertEquals(LiveTestResult.CannotRun(CannotRunWhy.NotSupported(listOf(LivePid.VehicleSpeed))), FuelTrims.result(drive.live(supported), MisfireCounts.NotRead))
    }
}
