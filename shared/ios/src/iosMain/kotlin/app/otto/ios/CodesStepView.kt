package app.otto.ios

import app.otto.garage.ClearEnd
import app.otto.garage.CodesStep
import app.otto.obd.DtcCode

sealed class CodesStepView

object CodesIdleView : CodesStepView()

object CodesScanningView : CodesStepView()

object CodesCheckingView : CodesStepView()

object CodesClearingView : CodesStepView()

class CodesScanFailedView internal constructor(val why: String) : CodesStepView()

class CodesAskingView internal constructor(val stored: List<StoredCodeView>) : CodesStepView()

class CodesRefusedView internal constructor(val why: String) : CodesStepView()

class CodesEndedView internal constructor(val end: String) : CodesStepView()

class StoredCodeView internal constructor(val code: String, val meaning: CodeMeaningView)

internal fun codesStepView(step: CodesStep, make: String?): CodesStepView = when (step) {
    CodesStep.Idle -> CodesIdleView
    CodesStep.Scanning -> CodesScanningView
    CodesStep.Checking -> CodesCheckingView
    CodesStep.Clearing -> CodesClearingView
    is CodesStep.ScanFailed -> CodesScanFailedView(step.why.name)
    is CodesStep.Asking -> CodesAskingView(step.stored.map { storedCodeView(it, make) })
    is CodesStep.Refused -> CodesRefusedView(step.why.name)
    is CodesStep.Ended -> CodesEndedView(endName(step.clear.end))
}

private fun storedCodeView(code: DtcCode, make: String?): StoredCodeView = StoredCodeView(code.value, codeMeaningView(code, make))

private fun endName(end: ClearEnd): String = when (end) {
    ClearEnd.Cleared -> "Cleared"
    is ClearEnd.CameBack -> "CameBack"
    ClearEnd.Unconfirmed -> "Unconfirmed"
}
