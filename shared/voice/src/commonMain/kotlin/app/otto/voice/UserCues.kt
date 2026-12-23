package app.otto.voice

object UserCues {
    fun read(said: String, before: List<ModelMessage>, live: LiveBlock, car: CarSnapshot, adapter: AdapterSeen): CueRead? {
        val words = wordsOf(said)
        val ottoLines = before.mapNotNull(::ottoWords)
        return when {
            FrustratedWords.namedIn(words) -> CueRead(UserCue.Frustrated, CueSource.Words)
            asksToRepeat(words) && repeatAnswered(before) -> CueRead(UserCue.Frustrated, CueSource.History)
            askedAgain(words, before, live) -> CueRead(UserCue.Frustrated, CueSource.History)
            asksToRepeat(words) && ottoLines.isNotEmpty() -> CueRead(UserCue.Repeat, CueSource.Words)
            SWEARING.containsMatchIn(words) -> CueRead(UserCue.Swearing, CueSource.Words)
            else -> TaskCues.read(words, lastExchange(before)?.let(::wordsOf), car, adapter)
        }
    }

    private enum class RepeatWords(val pattern: String) {
        SayThatAgain("\\bsay (that |it |this )?again\\b"),
        RepeatThat("\\brepeat( that| it| this| yourself)?( please)?$"),
        DidNotCatch("\\bi (didn't|did not|didnt|couldn't|could not|couldnt) (catch|hear|get) (that|it|you|what you said)( please)?$"),
        WhatWasThat("^(sorry )?(what did you say|what was that|pardon me|excuse me)$"),
        ComeAgain("^((sorry|what|huh) )?come again\\b"),
        OneMoreTime("\\b(say|tell|repeat|read) (that|it|this)( to me)? one more time\\b|^one more time( please)?$"),
        ;

        val regex = Regex(pattern)
    }

    private val ONLY_WORDS = setOf("what", "sorry", "pardon", "huh")

    internal enum class FrustratedWords(val pattern: String) {
        NotListening("\\byou('re not|re not| are not| aren't| arent| don't| dont| do not| never)( even)? listen(ing)?\\b"),
        AlreadyToldYou("\\balready told you\\b|\\btold you already\\b"),
        NotWhatIAsked("\\b(that's|that is|thats) not what i (asked|said|meant)\\b"),
        ThisIsNotWorking("\\bthis (isn't|is not|isnt) working\\b"),
        ForgetIt("^((oh|okay|ok|fine|well|just|never mind|nevermind|so) )*forget it\\b"),
        ;

        val regex = Regex(pattern)

        companion object {
            fun namedIn(words: String): Boolean = entries.any { it.regex.containsMatchIn(words) }
        }
    }

    private val SWEARING = Regex("\\b(fuck\\w*|shit|bullshit|dammit|damn it|god ?damn\\w*|wtf|bloody hell)\\b")

    private const val APOSTROPHES = "\u2018\u2019\u02BC"

    private const val FEWEST_WORDS_ASKED_AGAIN = 4
    private const val ASKED_AGAIN_WITHIN_TURNS = 2

    internal fun asksToRepeat(words: String): Boolean {
        if (words.isEmpty()) return false
        return words.split(' ').all { it in ONLY_WORDS } || RepeatWords.entries.any { it.regex.containsMatchIn(words) }
    }

    private fun askedAgain(words: String, before: List<ModelMessage>, live: LiveBlock): Boolean {
        if (live.newestAge != null) return false
        if (words.split(' ').size < FEWEST_WORDS_ASKED_AGAIN) return false
        if (before.mapNotNull(::ottoWords).lastOrNull()?.trimEnd()?.endsWith('?') != false) return false
        val userTurns = before.indices.filter { before[it] is ModelMessage.FromUser }.takeLast(ASKED_AGAIN_WITHIN_TURNS)
        return userTurns.any { at ->
            val asked = before[at] as? ModelMessage.UserSaid ?: return@any false
            wordsOf(asked.text) == words && answeredInWords(before.drop(at + 1).takeWhile { it !is ModelMessage.FromUser })
        }
    }

    private fun answeredInWords(reply: List<ModelMessage>): Boolean =
        reply.none { it is ModelMessage.ToolCalled } && reply.any { ottoWords(it) != null }

    private fun repeatAnswered(before: List<ModelMessage>): Boolean {
        val at = before.indexOfLast { it is ModelMessage.FromUser }
        val asked = before.getOrNull(at) as? ModelMessage.UserSaid ?: return false
        return asksToRepeat(wordsOf(asked.text)) && before.drop(at + 1).any { ottoWords(it) != null }
    }

    internal fun lastExchange(before: List<ModelMessage>): String? {
        val asked = before.indexOfLast { it is ModelMessage.UserSaid }
        val ottoLast = before.drop(asked + 1).mapNotNull(::ottoWords).lastOrNull() ?: return null
        return listOfNotNull((before.getOrNull(asked) as? ModelMessage.UserSaid)?.text, ottoLast).joinToString(" ")
    }

    internal fun ottoWords(message: ModelMessage): String? = when (message) {
        is ModelMessage.OttoSaid -> message.text
        is ModelMessage.ToolAnswered -> message.told
        else -> null
    }?.takeIf { it.isNotBlank() }

    internal fun wordsOf(said: String): String = said.lowercase()
        .map { if (it in APOSTROPHES) '\'' else it }
        .map { if (it.isLetterOrDigit() || it == '\'') it else ' ' }
        .joinToString("")
        .split(' ')
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}
