package app.otto.voice

private const val CUT = "…"
private const val ADAPTER_NAME = "(?:adapter|scanner|dongle|obd(?:$CUT| ?link))"
private const val ADAPTER = "(?:(?:your|the|my)(?:$CUT| $ADAPTER_NAME)|$ADAPTER_NAME)"
private const val IS = "(?:'s|'re|'m| is| are| am)"
private const val SO = "(?: (?:now|all|already|successfully|fully|properly|just|still|finally))*"
private const val LINKED = "(?:connected|paired|linked|hooked(?:$CUT| up))\\b(?! to\\b(?!$CUT| (?:your|the|my)(?:$CUT| (?:car\\b|truck|vehicle|phone|adapter|obd|scanner|dongle))))"

private class ClaimPattern(pattern: String) {
    val whole = Regex(pattern.replace(CUT, "\\b\\B"))
    val wholeOrCutShort = Regex(pattern.replace(CUT, "$"))
}

internal enum class ToolClaim(private val patterns: List<ClaimPattern>, val note: ModelMessage.AppRan, private val backs: (CarTools, List<ModelMessage>) -> Boolean) {
    AdapterConnected(
        listOf(
            ClaimPattern("\\b(?:$ADAPTER|it|you|we|i|everything)(?:$CUT|$IS$SO(?:$CUT| $LINKED))"),
            ClaimPattern("\\b(?:i|we)(?:'ve| have)?$SO(?: got(?:$CUT| (?:it|you|us|$ADAPTER)))?(?:$CUT| $LINKED)"),
            ClaimPattern("\\b$ADAPTER(?:$CUT|$IS$SO(?:$CUT| (?:working|online|talking(?:$CUT| to)|reading)\\b))"),
            ClaimPattern("^\\W*(?:(?:now|all)(?:$CUT| ))?(?:$CUT|$LINKED(?:$CUT| to(?:$CUT| (?:your|the)\\b)))"),
        ),
        ModelMessage.AppRan(
            "The adapter is not connected, so the app did not speak your reply, which said it was. Never say the adapter is " +
                "connected unless the app says so. If the user says it is plugged in, call connect_adapter now and say nothing more.",
        ),
        { tools, _ -> tools.adapter() is AdapterSeen.ConnectedNow },
    ),
    Saved(
        listOf(ClaimPattern("\\b(?:i(?:'ve| have| will|'ll)?(?: (?!(?:not|never)\\b)\\w+){0,2}|(?:that|it)(?:$CUT|'s| is| has(?:$CUT| been)))(?:$CUT| (?:saved|noted|updated|logged|recorded|added|stored)\\b)")),
        ModelMessage.AppRan(
            "The app saved nothing, so it did not speak your reply, which said you saved or noted something, but you called no tool. " +
                "If the user gave a car detail or a service, call the tool that saves it now and say nothing more. If nothing needs saving, say nothing.",
        ),
        { _, conversation -> conversation.drop(conversation.indexOfLast { it is ModelMessage.FromUser } + 1).any { it is ModelMessage.ToolCalled && it.call.name != OttoTool.CodePlaybook.toolName } },
    ),
    ;

    fun backed(tools: CarTools, conversation: List<ModelMessage>): Boolean = backs(tools, conversation)

    companion object {
        private val ASKED = Regex("^\\W*(?:is|are|was|were|do|does|did|has|have|had|can|could|will|would|should)\\b")
        private val HEDGED = Regex("\\b(?:if|once|when|whenever|until|till|unless|whether|after|before|as soon as|make sure|ensure|check that|wait for)\\b")

        fun isCorrection(message: ModelMessage): Boolean = entries.any { it.note == message }

        fun heardIn(clause: String): ToolClaim? {
            val words = plain(clause)
            if (words.trimEnd().endsWith('?') || ASKED.containsMatchIn(words)) return null
            return entries.firstOrNull { claim -> claim.patterns.any { it.whole.startIn(words) != null } }
        }

        fun mayStartAt(wordsSoFar: String): Int? {
            val words = plain(wordsSoFar).trimEnd()
            if (ASKED.containsMatchIn(words)) return null
            return entries.flatMap { it.patterns }.mapNotNull { it.wholeOrCutShort.startIn(words) }.minOrNull()
        }

        private fun Regex.startIn(words: String): Int? = find(words)?.range?.first?.takeUnless { HEDGED.containsMatchIn(words.substring(0, it)) }

        private fun plain(words: String) = words.map { if (it == '\u2019') '\'' else it.lowercaseChar() }.joinToString("")
    }
}
