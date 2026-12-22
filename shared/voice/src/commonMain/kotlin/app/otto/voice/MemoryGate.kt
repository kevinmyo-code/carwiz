package app.otto.voice

import app.otto.model.CarId

object MemoryGate {
    const val MOST_CHANGES = 5
    const val MOST_CHARS = 140
    const val MOST_ASK_CHARS = 90

    private val longNumber = Regex("""\d(?:[ .()\-]{0,2}\d){6,}""")
    private val vin = Regex("""\b(?=[A-HJ-NPR-Z0-9]*\d)[A-HJ-NPR-Z0-9]{17}\b""", RegexOption.IGNORE_CASE)
    private val spacedVin = Regex("""\b(?:[A-HJ-NPR-Z0-9][ -]?){16}[A-HJ-NPR-Z0-9]\b""")
    private val oneQuestion = Regex("""[^.!?\n]+\?""")
    private const val LEAST_VIN_DIGITS = 5
    private val mac = Regex("""\b(?:[0-9A-F]{2}(?::[0-9A-F]{2}){5}|[0-9A-F]{2}(?:-[0-9A-F]{2}){5}|[0-9A-F]{12})\b""", RegexOption.IGNORE_CASE)

    data class Gated(val kept: List<MemoryChange>, val note: String?, val refused: List<String>, val profile: List<ProfileAnswer>)

    fun check(distilled: Distilled.Changes, sent: List<Remembered>, car: CarId?): Gated {
        val note = distilled.note.trim()
        val noteRefusal = textRefusal(note)?.said
        val byId = sent.associateBy { it.id }
        val texts = sent.map { plainWords(it.text) }.toMutableSet()
        val touched = mutableSetOf<MemoryId>()
        val kept = mutableListOf<MemoryChange>()
        val refused = listOfNotNull(noteRefusal?.let { "the note: $it" }).toMutableList()
        distilled.changes.forEach { change ->
            val refusal = if (kept.size == MOST_CHANGES) "past the limit of $MOST_CHANGES" else refusal(change, byId, texts, touched, car)
            if (refusal != null) {
                refused += refusal
                return@forEach
            }
            val askRefusal = askOf(change)?.let { askRefusal(it, change, byId) }
            askRefusal?.let { refused += "the follow-up question: $it" }
            kept += if (askRefusal == null) change else withoutAsk(change)
            textOf(change)?.let { texts += plainWords(it) }
            idOf(change)?.let { touched += it }
        }
        val bySlot = distilled.profile.distinct().groupBy { it.slot }
        refused += bySlot.filterValues { it.size > 1 }.keys.map { "two answers for the profile field ${it.wire}" }
        val single = bySlot.values.mapNotNull { it.singleOrNull() }
        val answerRefusals = single.associateWith(::answerRefusal).filterValues { it != null }
        refused += answerRefusals.map { (answer, refusal) -> "the profile field ${answer.slot.wire}: ${refusal?.said}" }
        return Gated(kept, note.takeIf { noteRefusal == null }, refused, single - answerRefusals.keys)
    }

    internal fun refusal(text: String, known: List<Remembered>): TextRefusal? =
        textRefusal(text) ?: TextRefusal.Duplicate.takeIf { known.any { plainWords(it.text) == plainWords(text) } }

    internal fun answerRefusal(answer: ProfileAnswer): TextRefusal? = when (answer) {
        is ProfileChoice, is RepairBudget -> null
        is PreferredShop -> listOfNotNull(answer.name, answer.place).firstNotNullOfOrNull(::textRefusal)
    }

    private fun refusal(change: MemoryChange, byId: Map<MemoryId, Remembered>, texts: Set<String>, touched: Set<MemoryId>, car: CarId?): String? {
        textOf(change)?.trim()?.let { text ->
            textRefusal(text)?.let { return it.said }
            if (plainWords(text) in texts) return TextRefusal.Duplicate.said
        }
        return when (change) {
            is MemoryChange.Learn -> "a car memory from a call with no car".takeIf { change.kind != MemoryKind.AboutUser && car == null }
            is MemoryChange.Replace -> idRefusal(change.id, byId, touched)
            is MemoryChange.Mentioned -> idRefusal(change.id, byId, touched)
            is MemoryChange.Resolve -> idRefusal(change.id, byId, touched)
                ?: "a resolve of something that is not an open issue".takeIf { (byId[change.id] as? Remembered.OpenIssue)?.state != IssueState.Open }
        }
    }

    private fun idRefusal(id: MemoryId, byId: Map<MemoryId, Remembered>, touched: Set<MemoryId>): String? = when {
        id !in byId -> "an id that was not sent"
        id in touched -> "a second change to one memory"
        else -> null
    }

    private fun textRefusal(text: String): TextRefusal? = when {
        text.isBlank() -> TextRefusal.Blank
        text.length > MOST_CHARS -> TextRefusal.TooLong
        longNumber.containsMatchIn(text) -> TextRefusal.LongNumber
        vin.containsMatchIn(text) || spacedVin.findAll(text).any(::looksLikeAVin) -> TextRefusal.Vin
        mac.containsMatchIn(text) -> TextRefusal.MacAddress
        else -> null
    }

    private fun askRefusal(ask: String, change: MemoryChange, byId: Map<MemoryId, Remembered>): String? = when {
        !aboutAnIssue(change, byId) -> "not about an issue"
        ask.length > MOST_ASK_CHARS -> "over $MOST_ASK_CHARS characters"
        !oneQuestion.matches(ask.trim()) -> "not one question"
        else -> textRefusal(ask)?.said
    }

    private fun aboutAnIssue(change: MemoryChange, byId: Map<MemoryId, Remembered>): Boolean = when (change) {
        is MemoryChange.Learn -> change.kind == MemoryKind.OpenIssue
        is MemoryChange.Replace -> byId[change.id] is Remembered.OpenIssue
        is MemoryChange.Mentioned, is MemoryChange.Resolve -> false
    }

    private fun askOf(change: MemoryChange): String? = when (change) {
        is MemoryChange.Learn -> change.ask
        is MemoryChange.Replace -> change.ask
        is MemoryChange.Mentioned, is MemoryChange.Resolve -> null
    }

    private fun withoutAsk(change: MemoryChange): MemoryChange = when (change) {
        is MemoryChange.Learn -> change.copy(ask = null)
        is MemoryChange.Replace -> change.copy(ask = null)
        is MemoryChange.Mentioned, is MemoryChange.Resolve -> change
    }

    private fun textOf(change: MemoryChange): String? = when (change) {
        is MemoryChange.Learn -> change.text
        is MemoryChange.Replace -> change.text
        is MemoryChange.Mentioned -> null
        is MemoryChange.Resolve -> null
    }

    private fun idOf(change: MemoryChange): MemoryId? = when (change) {
        is MemoryChange.Learn -> null
        is MemoryChange.Replace -> change.id
        is MemoryChange.Mentioned -> change.id
        is MemoryChange.Resolve -> change.id
    }

    private fun looksLikeAVin(match: MatchResult): Boolean =
        match.value.any { it == ' ' || it == '-' } && match.value.count(Char::isDigit) >= LEAST_VIN_DIGITS

    internal fun plainWords(text: String): String = text.trim().lowercase()
}
