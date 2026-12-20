package app.otto.cartools

import app.otto.garage.TakeStep
import app.otto.obd.DtcCode
import app.otto.voice.CallAsk

fun TakeStep.callAsk(): CallAsk = when (this) {
    is TakeStep.CodeCameBack -> CallAsk.cameBack(said(codes), fix)
    is TakeStep.FixFirst -> CallAsk.checkFirst(said(codes), first)
    is TakeStep.ServiceOverdue -> CallAsk.service(due.item)
    is TakeStep.UnexplainedCode -> CallAsk.findCause(said(codes))
    is TakeStep.ConfirmFix -> CallAsk.confirmFix(said(codes), fix)
    is TakeStep.OpenIssue -> CallAsk.openIssue(text)
    is TakeStep.ServiceSoon -> CallAsk.service(due.item)
}

private fun said(codes: List<DtcCode>): List<String> = codes.map { it.value }
