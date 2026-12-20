package app.otto.ios

import app.otto.garage.OttosTake
import app.otto.garage.SavedCar
import app.otto.garage.TakeStep
import app.otto.garage.ottosTake
import app.otto.model.Units
import app.otto.obd.DtcCode
import kotlin.time.Instant

sealed class TakeView

object TakeNeedsScanView : TakeView()

object TakeAllClearView : TakeView()

class TakeStepsView internal constructor(val steps: List<TakeStepView>) : TakeView()

sealed class TakeStepView

class TakeCameBackView internal constructor(val codes: String, val fix: String?) : TakeStepView()

class TakeFixFirstView internal constructor(val codes: String, val first: String, val then: String?) : TakeStepView()

class TakeServiceView internal constructor(val due: ServiceDueView) : TakeStepView()

class TakeUnexplainedView internal constructor(val codes: String, val count: Int) : TakeStepView()

class TakeConfirmView internal constructor(val codes: String, val fix: String?) : TakeStepView()

class TakeOpenIssueView internal constructor(val text: String) : TakeStepView()

internal fun takeView(car: SavedCar, openIssues: List<String>, units: Units, now: Instant): TakeView = when (val take = car.ottosTake(now, openIssues)) {
    OttosTake.NeedsScan -> TakeNeedsScanView
    OttosTake.AllClear -> TakeAllClearView
    is OttosTake.Steps -> TakeStepsView(take.steps.map { stepView(it, units) })
}

private fun stepView(step: TakeStep, units: Units): TakeStepView = when (step) {
    is TakeStep.CodeCameBack -> TakeCameBackView(shown(step.codes), step.fix?.said)
    is TakeStep.FixFirst -> TakeFixFirstView(shown(step.codes), step.first.said, step.then?.said)
    is TakeStep.ServiceOverdue -> TakeServiceView(checkNotNull(dueView(step.due, units)) { "an overdue service has a record" })
    is TakeStep.UnexplainedCode -> TakeUnexplainedView(shown(step.codes), step.codes.size)
    is TakeStep.ConfirmFix -> TakeConfirmView(shown(step.codes), step.fix?.said)
    is TakeStep.OpenIssue -> TakeOpenIssueView(step.text)
    is TakeStep.ServiceSoon -> TakeServiceView(checkNotNull(dueView(step.due, units)) { "the next service has a record" })
}

private fun shown(codes: List<DtcCode>): String = codes.joinToString { it.value }
