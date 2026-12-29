package app.otto.voice

import kotlinx.datetime.TimeZone

internal object ClearWords {
    fun ask(codes: List<String>): String {
        val them = if (codes.size == 1) "it" else "them"
        return "It's holding ${spoken(codes)}. If I clear $them, the saved snapshot goes too, and it could fail an emissions test until you've " +
            "driven it a while. If the problem's still there, the light comes back. Want me to clear $them?"
    }

    const val ASKED =
        "(not cleared yet: the app read the warning below to the user and asked whether to clear the codes. The user's answer " +
            "decides it, and the app clears them only on a plain yes.)"

    val NOT_CLEARED = "Not cleared: the user did not say yes, so nothing was sent to the car. If they still want it, call ${OttoTool.ClearCodes.toolName} again."

    internal val QUESTION = YesQuestion(
        asked = ASKED,
        unanswered = NOT_CLEARED,
        underWay = "Being cleared now: the user said yes. The app gives you the result once it is known. Until then, never say that the codes are gone " +
            "or that nothing was sent to the car, and never call ${OttoTool.ClearCodes.toolName} again.",
    )

    fun told(stop: ClearStop): String = when (stop) {
        ClearStop.CarRefused -> "Not cleared: the clear was sent and the car turned it down, so its codes are unchanged. Tell the user: ${stop.line}"
        else -> "Not cleared, and nothing was sent to the car. Tell the user: ${stop.line}"
    }

    fun line(outcome: ClearOutcome): String = when (outcome) {
        is ClearOutcome.Stopped -> outcome.why.line
        is ClearOutcome.Sent -> when (val sent = outcome.sent) {
            ClearSent.Cleared ->
                "Done, no codes now. That doesn't mean it's fixed, though. If the problem's still there, the light comes back after some driving."
            is ClearSent.CameBack ->
                "I tried, but ${spoken(sent.codes)} ${if (sent.codes.size == 1) "is" else "are"} still there. So the problem is too, and it needs " +
                    "fixing before a clear will stick."
            ClearSent.Unconfirmed -> "I sent it, but the car stopped answering, so I can't tell if it worked."
        }
    }

    fun result(outcome: ClearOutcome): String = when (outcome) {
        is ClearOutcome.Stopped -> told(outcome.why)
        is ClearOutcome.Sent -> when (val sent = outcome.sent) {
            ClearSent.Cleared -> "Cleared: the read after the clear found no stored codes. The erase worked, which does not mean the fault is fixed."
            is ClearSent.CameBack -> "Sent, but the read after the clear still found ${spoken(sent.codes)} stored, so that fault is still there."
            ClearSent.Unconfirmed -> "Sent, but the read after the clear failed, so whether the codes were erased is not known."
        }
    }

    fun fact(clear: LastClear, zone: TimeZone): String {
        val day = CalendarDay.onPhone(clear.at, zone)
        val codes = spoken(clear.codes)
        return when (val sent = clear.sent) {
            ClearSent.Cleared -> "- Codes cleared: the user had you clear $codes on $day, and the read after it found none stored. A code missing since then was cleared by the user, not by a seller."
            is ClearSent.CameBack -> "- Codes cleared: the user had you clear $codes on $day, and ${spoken(sent.codes)} stayed stored."
            ClearSent.Unconfirmed -> "- Codes cleared: the user had you clear $codes on $day, but the car stopped answering, so it is not known whether the erase worked."
        }
    }

    private fun spoken(codes: List<String>): String = when (codes.size) {
        0 -> "no codes"
        1 -> codes.single()
        else -> codes.dropLast(1).joinToString(", ") + " and " + codes.last()
    }
}
