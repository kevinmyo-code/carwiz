package app.otto.voice

private const val ADAPTER = "(?:(?:your|the|my) )?(?:adapter|scanner|dongle|obd ?link)"
private const val IS = "(?:'s|'re|'m| is| are| am)"
private const val SO = "(?: (?:now|all|already|successfully|fully|properly|just|still|finally))*"
private const val LINKED = "(?:connected|paired|linked|hooked up)\\b(?! to\\b(?! (?:your|the|my) (?:car\\b|truck|vehicle|phone|adapter|obd|scanner|dongle)))"

internal enum class ToolClaim(private val patterns: List<Regex>, val note: ModelMessage.AppRan, private val backs: (CarTools, List<ModelMessage>) -> Boolean) {
    AdapterConnected(
        listOf(
            Regex("\\b(?:$ADAPTER|it|you|we|i|everything)$IS$SO $LINKED"),
            Regex("\\b(?:i|we)(?:'ve| have)?$SO(?: got (?:it|you|us|$ADAPTER))? $LINKED"),
            Regex("\\b$ADAPTER$IS$SO (?:working|online|talking to|reading)\\b"),
            Regex("^\\W*(?:(?:now|all) )?$LINKED to (?:your|the)\\b"),
        ),
        ModelMessage.AppRan(
            "The adapter is not connected, so the app did not speak your reply, which said it was. Never say the adapter is " +
                "connected unless the app says so. If the user says it is plugged in, call connect_adapter now and say nothing more.",
        ),
        { tools, _ -> tools.adapter() is AdapterSeen.ConnectedNow },
    ),
    Saved(
        listOf(Regex("\\b(?:i(?:'ve| have| will|'ll)?(?: (?!(?:not|never)\\b)\\w+){0,2}|(?:that|it)(?:'s| is| has been)) (?:saved|noted|updated|logged|recorded|added|stored)\\b")),
        ModelMessage.AppRan(
            "The app saved nothing, so it did not speak your reply, which said you saved or noted something, but you called no tool. " +
                "If the user gave a car detail or a service, call the tool that saves it now and say nothing more. If nothing needs saving, say nothing.",
        ),
        { _, conversation -> conversation.drop(conversation.indexOfLast { it is ModelMessage.FromUser } + 1).any { it.saves } },
    ),
    ;

    fun backed(tools: CarTools, conversation: List<ModelMessage>): Boolean = backs(tools, conversation)

    companion object {
        private val ASKED = Regex("^\\W*(?:is|are|was|were|do|does|did|has|have|had|can|could|will|would|should)\\b")
        private val HEDGED = Regex("\\b(?:if|once|when|whenever|until|till|unless|whether|after|before|as soon as|make sure|ensure|check that|wait for)\\b")

        private val ModelMessage.saves: Boolean
            get() = this is ModelMessage.ToolCalled && call.name !in LookUpsAhead.TOOL_NAMES || this is ModelMessage.AppRan && OttoBrief.FEEDBACK_SAVED in text

        fun isCorrection(message: ModelMessage): Boolean = entries.any { it.note == message }

        fun heardIn(clause: String): ToolClaim? {
            val words = plain(clause)
            if (words.trimEnd().endsWith('?') || ASKED.containsMatchIn(words)) return null
            return entries.firstOrNull { claim -> claim.patterns.any { it.claims(words) } }
        }

        private fun Regex.claims(words: String): Boolean {
            val said = find(words) ?: return false
            return !HEDGED.containsMatchIn(words.substring(0, said.range.first))
        }

        private fun plain(words: String) = words.map { if (it == '\u2019') '\'' else it.lowercaseChar() }.joinToString("")
    }
}
