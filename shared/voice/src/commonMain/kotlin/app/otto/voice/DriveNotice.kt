package app.otto.voice

import kotlin.math.roundToInt

internal object DriveNotice {
    const val RULE = "The app's drive watch raised this while the user drives. The user said nothing. Tell them in one or two short " +
        "sentences, about 25 words, leading with the fact. Do not greet, do not ask a question, and do not repeat it later."

    fun text(alerts: List<CarAlert>): String = (listOf(RULE) + alerts.sortedBy { it.kind }.map(::facts)).joinToString(" ")

    private fun facts(alert: CarAlert): String = when (alert) {
        is CarAlert.HotEngine -> "${heat(alert)} Tell them to pull over when safe and switch the engine off. ${tone(Tone.Steady)}"
        is CarAlert.NewCodes -> "${codes(alert.codes)} Say what it means and whether to keep driving. ${tone(Tone.Concerned)}"
        is CarAlert.TrimMoved ->
            "Bank ${alert.bank} long-term fuel trim went from ${trim(alert.from)} to ${trim(alert.to)} this drive. " +
                "${direction(alert.to)} Not urgent. ${tone(Tone.Concerned)}"
        is CarAlert.TrimBeyond ->
            "Bank ${alert.bank} short plus long-term trim held at ${trim(alert.total)} for ${alert.heldFor.inWholeSeconds} s, " +
                "running ${if (alert.total > 0) "lean" else "rich"}. Not urgent. ${tone(Tone.Concerned)}"
        is CarAlert.CarSilent ->
            "The car stopped answering for ${alert.silentFor.inWholeSeconds} s at speed. The adapter may be loose. " +
                "Tell them to check it only once parked. ${tone(Tone.Advisor)}"
    }

    private fun heat(alert: CarAlert.HotEngine): String {
        val limit = "above the ${alert.limit} ${alert.unit.symbol} limit"
        if (alert.earlier) return "Earlier on this drive, coolant hit ${alert.coolant} ${alert.unit.symbol}, $limit. Lead with this, and say it was earlier."
        return "Coolant is ${alert.coolant} ${alert.unit.symbol}, $limit. Lead with this."
    }

    private fun codes(codes: List<NewCarCode>): String {
        val only = codes.singleOrNull()
        if (only != null) return "New ${kind(only)} code ${only.code.code} on this drive: ${only.code.meaning}."
        return codes.joinToString("; ", "New codes on this drive: ", ".") { "${it.code.code}, ${kind(it)}: ${it.code.meaning}" }
    }

    private fun kind(code: NewCarCode): String = if (code.pending) "pending" else "stored"

    private fun direction(to: Double): String =
        if (to > 0) "Positive means the computer is adding fuel." else "Negative means the computer is taking fuel away."

    private fun trim(percent: Double): String {
        val whole = percent.roundToInt()
        return "${if (whole > 0) "+" else ""}$whole %"
    }

    private fun tone(tone: Tone): String = "Tone ${tone.word}."
}
