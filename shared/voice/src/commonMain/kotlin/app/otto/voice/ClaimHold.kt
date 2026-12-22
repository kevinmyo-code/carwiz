package app.otto.voice

internal class ClaimHold(private val backed: (ToolClaim) -> Boolean) {
    private val clause = StringBuilder()
    private val held = StringBuilder()
    private var claim: ToolClaim? = null
    private var inFirstClause = true
    private var letGoTo = 0

    class End(val words: String, val unbacked: ToolClaim?)

    fun feed(text: String): String = buildString {
        text.forEach { char ->
            when {
                claim != null -> held.append(char)
                clause.isEmpty() && char.isWhitespace() -> append(char)
                else -> {
                    clause.append(char)
                    if (char in CLAUSE_ENDS) letGo(this) else if (char.isWhitespace() && inFirstClause) letSafeWordsGo(this)
                }
            }
        }
    }

    fun end(rest: String, toolsCalled: Boolean): End {
        val words = feed(rest) + buildString { if (claim == null) letGo(this) }
        val heldClaim = claim ?: return End(words, null)
        return when {
            toolsCalled -> End(words, null)
            backed(heldClaim) -> End(words + held, null)
            else -> End(words, heldClaim)
        }
    }

    private fun letSafeWordsGo(out: StringBuilder) {
        val safeTo = (ToolClaim.mayStartAt(clause.toString()) ?: clause.length).coerceAtLeast(letGoTo)
        if (letGoTo == 0 && !ReplySentences.readsAsFirstPiece(clause.substring(0, safeTo))) return
        out.append(clause.substring(letGoTo, safeTo))
        letGoTo = safeTo
    }

    private fun letGo(out: StringBuilder) {
        val words = clause.toString()
        clause.clear()
        claim = ToolClaim.heardIn(words)
        (if (claim == null) out else held).append(words.substring(letGoTo))
        letGoTo = 0
        inFirstClause = false
    }

    private companion object {
        const val CLAUSE_ENDS = ".!?,;\n"
    }
}
