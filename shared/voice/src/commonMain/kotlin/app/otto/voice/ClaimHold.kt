package app.otto.voice

internal class ClaimHold(private val backed: (ToolClaim) -> Boolean) {
    private val clause = StringBuilder()
    private val held = StringBuilder()
    private var claim: ToolClaim? = null
    val hasClaim: Boolean get() = claim != null

    class End(val words: String, val unbacked: ToolClaim?)

    fun feed(text: String): String = buildString {
        text.forEach { char ->
            when {
                claim != null -> held.append(char)
                clause.isEmpty() && char.isWhitespace() -> append(char)
                else -> {
                    clause.append(char)
                    if (char in CLAUSE_ENDS) letGo(this)
                }
            }
        }
    }

    fun endClause(rest: String): String = feed(rest) + buildString { if (claim == null) letGo(this) }

    fun end(rest: String, toolsCalled: Boolean): End {
        val words = endClause(rest)
        val heldClaim = claim ?: return End(words, null)
        return when {
            toolsCalled -> End(words, null)
            backed(heldClaim) -> End(words + held, null)
            else -> End(words, heldClaim)
        }
    }

    private fun letGo(out: StringBuilder) {
        val words = clause.toString()
        clause.clear()
        claim = ToolClaim.heardIn(words)
        (if (claim == null) out else held).append(words)
    }

    private companion object {
        const val CLAUSE_ENDS = ".!?,;\n"
    }
}
