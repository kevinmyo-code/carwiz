package app.otto.ios

import app.otto.cartools.callAsk
import app.otto.garage.OttosTake
import app.otto.garage.SavedCar
import app.otto.garage.TakeStep
import app.otto.garage.ottosTake
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.voice.CallAsk
import kotlin.time.Instant

sealed class TakeView

object TakeNeedsScanView : TakeView()

object TakeAllClearView : TakeView()

object TakeStillCheckingView : TakeView()

class TakeStepsView internal constructor(val steps: List<TakeStepView>) : TakeView()

sealed class TakeStepView(val ask: CallAsk)

class TakeCameBackView internal constructor(val codes: String, val fix: String?, ask: CallAsk) : TakeStepView(ask)

class TakeFixFirstView internal constructor(val codes: String, val first: String, val then: String?, ask: CallAsk) : TakeStepView(ask)

class TakeServiceView internal constructor(val due: ServiceDueView, ask: CallAsk) : TakeStepView(ask)

class TakeUnexplainedView internal constructor(val codes: String, val count: Int, ask: CallAsk) : TakeStepView(ask)

class TakeConfirmView internal constructor(val codes: String, val fix: String?, ask: CallAsk) : TakeStepView(ask)

class TakeOpenIssueView internal constructor(val text: String, ask: CallAsk) : TakeStepView(ask)

internal fun takeView(car: SavedCar, openIssues: List<String>, units: Units, now: Instant): TakeView = when (val take = car.ottosTake(now, openIssues)) {
    OttosTake.NeedsScan -> TakeNeedsScanView
    OttosTake.AllClear -> TakeAllClearView
    OttosTake.StillChecking -> TakeStillCheckingView
    is OttosTake.Steps -> TakeStepsView(take.steps.map { stepView(it, units) })
}

private fun stepView(step: TakeStep, units: Units): TakeStepView {
    val ask = step.callAsk()
    return when (step) {
        is TakeStep.CodeCameBack -> TakeCameBackView(shown(step.codes), step.fix?.said, ask)
        is TakeStep.FixFirst -> TakeFixFirstView(shown(step.codes), step.first.said, step.then?.said, ask)
        is TakeStep.ServiceOverdue -> TakeServiceView(checkNotNull(dueView(step.due, units)) { "an overdue service has a record" }, ask)
        is TakeStep.UnexplainedCode -> TakeUnexplainedView(shown(step.codes), step.codes.size, ask)
        is TakeStep.ConfirmFix -> TakeConfirmView(shown(step.codes), step.fix?.said, ask)
        is TakeStep.OpenIssue -> TakeOpenIssueView(step.text, ask)
        is TakeStep.ServiceSoon -> TakeServiceView(checkNotNull(dueView(step.due, units)) { "the next service has a record" }, ask)
    }
}

private fun shown(codes: List<DtcCode>): String = codes.joinToString { it.value }
