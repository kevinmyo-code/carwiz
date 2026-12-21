package app.otto.voice

import kotlinx.datetime.TimeZone

internal object ClearWords {
    fun ask(codes: List<String>): String {
        val them = if (codes.size == 1) "it" else "them"
        return "The car stores ${spoken(codes)}. Clearing erases $them and the freeze frame, and resets the readiness monitors, so the car can fail " +
            "an emissions test until it has driven enough to finish them. If the fault is still there, the light will come back. " +
            "Should I clear $them?"
    }

    const val ASKED =
        "(not cleared yet: the app read the warning below to the user and asked whether to clear the codes. The user's answer " +
            "decides it, and the app clears them only on a plain yes.)"

    val NOT_CLEARED = "Not cleared: the user did not say yes, so nothing was sent to the car. If they still want it, call ${OttoTool.ClearCodes.toolName} again."

    fun told(stop: ClearStop): String = when (stop) {
        ClearStop.CarRefused -> "Not cleared: the clear was sent and the car turned it down, so its codes are unchanged. Tell the user: ${stop.line}"
        else -> "Not cleared, and nothing was sent to the car. Tell the user: ${stop.line}"
    }

    fun line(outcome: ClearOutcome): String = when (outcome) {
        is ClearOutcome.Stopped -> outcome.why.line
        is ClearOutcome.Sent -> when (val sent = outcome.sent) {
            ClearSent.Cleared ->
                "Done. The car reads no stored codes now, so the erase worked. That doesn't mean the fault is fixed: if it's still " +
                    "there, the code and the light will come back after some driving."
            is ClearSent.CameBack ->
                "I sent the clear, but the car still stores ${spoken(sent.codes)}. The fault is still there, so it needs fixing before a clear will stick."
            ClearSent.Unconfirmed -> "I sent the clear, but the car stopped answering, so I can't tell whether it worked."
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
