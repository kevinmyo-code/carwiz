package app.otto.voice

class ClearCodesTool(private val tools: CarTools, private val log: VoiceLog) {
    private var askedOnTurn: Int? = null
    private var clearing = false

    suspend fun admit(): ToolOutcome = if (clearing) ToolOutcome.Told(ClearWords.QUESTION.underWay) else checked()

    private suspend fun checked(): ToolOutcome = when (val check = tools.clearCheck()) {
        is ClearStart.Ready -> ToolOutcome.ClearAsk(check.codes)
        is ClearStart.Stopped -> ToolOutcome.Told(ClearWords.told(check.why)).also { log.write("clear_codes stopped reason=${check.why}") }
    }

    fun asked(turn: Int) {
        askedOnTurn = turn
        log.write("clear_codes asked")
    }

    fun interrupted() {
        if (askedOnTurn == null) return
        askedOnTurn = null
        log.write("clear_codes voided")
    }

    internal fun answered(turn: Int, userSaid: String?): AnsweredYes? {
        val asked = askedOnTurn ?: return null
        askedOnTurn = null
        if (asked == turn - 1 && PlainYes.ClearCodes.heard(userSaid)) return AnsweredYes(OttoTool.ClearCodes, ClearWords.QUESTION, run = ::clear)
        log.write("clear_codes dropped")
        return null
    }

    private suspend fun clear(): Settled {
        val stored = tools.car().codesRead.map { it.code }
        clearing = true
        val outcome = try {
            tools.clearCodes()
        } finally {
            clearing = false
        }
        log.write("clear_codes outcome=${outcomeName(outcome)}")
        return Settled(ClearWords.result(outcome), ClearWords.line(outcome), ClearedCard.of(stored, outcome))
    }

    private fun outcomeName(outcome: ClearOutcome): String = when (outcome) {
        is ClearOutcome.Stopped -> "stopped_${outcome.why}"
        is ClearOutcome.Sent -> outcome.sent::class.simpleName ?: "Sent"
    }
}
