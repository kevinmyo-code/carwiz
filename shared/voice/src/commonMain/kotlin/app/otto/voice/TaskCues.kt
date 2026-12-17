package app.otto.voice

internal object TaskCues {
    fun read(words: String, lastExchange: String?, car: CarSnapshot, adapter: AdapterSeen): CueRead? = when {
        adapter !is AdapterSeen.ConnectedNow && car !is CarSnapshot.Guest && saysPluggedIn(words) -> CueRead(UserCue.AdapterPluggedIn, CueSource.Words)
        lastExchange != null && skipsTheService(words, lastExchange) -> CueRead(UserCue.ServiceSkipped, CueSource.History)
        hasCodes(car) && CODES_ASKED.containsMatchIn(words) -> CueRead(UserCue.CodesAsked, CueSource.Words)
        else -> null
    }

    private val ADAPTER = Regex("\\b(adapter|obd|obd2|obdii|dongle|scanner|scan tool|code reader)\\b")
    private val PLUGGED = Regex("\\b(plugged|hooked)\\b")
    private val PLUGGED_IT_IN = Regex("\\b(plugged|hooked) (it|that|this) (in|up)\\b")
    private val NOT_PLUGGED = Regex("\\b(not|never|haven't|havent|have not|didn't|didnt|did not|isn't|isnt|is not|wasn't|wasnt) (\\w+ ){0,2}(plugged|hooked)\\b|\\b(where|how)\\b")

    private fun saysPluggedIn(words: String): Boolean =
        PLUGGED.containsMatchIn(words) && !NOT_PLUGGED.containsMatchIn(words) &&
            (ADAPTER.containsMatchIn(words) || PLUGGED_IT_IN.containsMatchIn(words))

    private val SERVICES = listOf(Regex("\\boil\\b"), Regex("\\b(tire|tyre)s?\\b|\\brotat"), Regex("\\bbrakes?\\b"))
    private val NOT_KNOWN = Regex(
        "\\b(no idea|no clue|not sure|don't know|dont know|do not know|don't remember|dont remember|do not remember|" +
            "can't remember|cant remember|cannot remember|skip( it| that)?|pass on (it|that))\\b",
    )
    private val SAYS_WHEN = Regex("\\d|\\b(ago|today|yesterday|week|weeks|month|months|year|years|spring|summer|fall|autumn|winter)\\b")

    private fun skipsTheService(words: String, lastExchange: String): Boolean =
        SERVICES.count { it.containsMatchIn(lastExchange) } == 1 && NOT_KNOWN.containsMatchIn(words) && !SAYS_WHEN.containsMatchIn(words)

    private val CODES_ASKED = Regex("\\b(check engine|engine light|warning light|codes?|what's wrong|whats wrong|what is wrong|wrong with)\\b")

    private fun hasCodes(car: CarSnapshot): Boolean = (car as? CarSnapshot.Scanned)?.codes?.isNotEmpty() == true
}
