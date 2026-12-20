package app.otto.cartools

import app.otto.garage.TakeStep
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.model.ServiceDue
import app.otto.model.ServiceItem
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals

class TakeAsksTest {
    private val p0171 = DtcCode.parse("P0171")!!
    private val p0174 = DtcCode.parse("P0174")!!
    private val p0420 = DtcCode.parse("P0420")!!

    private fun asked(step: TakeStep): String = step.callAsk().words

    @Test
    fun aCodeThatCameBackAsksWhatNow() {
        assertEquals("P0171 came back after the vacuum leak fix. What now?", asked(TakeStep.CodeCameBack(listOf(p0171), RepairKind.VacuumLeak)))
        assertEquals("P0171 came back after the fix. What now?", asked(TakeStep.CodeCameBack(listOf(p0171), null)))
    }

    @Test
    fun theFixToTryFirstAsksForHelpCheckingIt() {
        assertEquals("Help me check the vacuum leak for P0171, P0174.", asked(TakeStep.FixFirst(listOf(p0171, p0174), RepairKind.VacuumLeak, RepairKind.MafSensor)))
    }

    @Test
    fun aServiceStepAsksForHelpAndToLogIt() {
        assertEquals("Help me with the oil change. Log it if I've done it.", asked(TakeStep.ServiceOverdue(ServiceDue.Overdue(ServiceItem.OilChange, Miles(200), daysOver = 48))))
        assertEquals("Help me with the brake pad check. Log it if I've done it.", asked(TakeStep.ServiceSoon(ServiceDue.DueSoon(ServiceItem.BrakePads, Miles(400), daysLeft = 13))))
    }

    @Test
    fun aCodeWithNoDiagnosisAsksForTheCause() {
        assertEquals("Help me find the cause of P0420.", asked(TakeStep.UnexplainedCode(listOf(p0420))))
    }

    @Test
    fun aFixToConfirmAsksWhetherItClearedTheCode() {
        assertEquals("Did the vacuum leak fix clear P0171?", asked(TakeStep.ConfirmFix(listOf(p0171), RepairKind.VacuumLeak)))
        assertEquals("Did the fix clear P0171?", asked(TakeStep.ConfirmFix(listOf(p0171), null)))
    }

    @Test
    fun anOpenIssueAsksToLookAtIt() {
        assertEquals("Let's look at this: Shakes above 60 mph", asked(TakeStep.OpenIssue("Shakes above 60 mph")))
    }
}
