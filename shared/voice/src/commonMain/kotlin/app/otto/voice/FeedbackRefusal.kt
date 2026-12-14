package app.otto.voice

enum class FeedbackRefusal(val wire: String, val told: String) {
    NotValid(
        "not_valid",
        "Not sent: type must be suggestion or problem, and summary must be the one-line summary the user said yes to.",
    ),
    NotReadBack(
        "not_read_back",
        "Not sent: first read the summary back to the user in one line and ask whether to send it. Send it only after they say yes.",
    ),
    Declined("declined", "Not sent: the user did not say yes. Tell them in a few words that nothing was sent."),
    ;

    companion object {
        private val declineLeads = listOf("no", "nope", "nah", "dont", "cancel", "stop", "never mind", "not now", "forget it").map(::spokenWords)

        private val turnRules: List<Pair<FeedbackRefusal, (FeedbackTurn) -> Boolean>> = listOf(
            NotReadBack to { turn -> !turn.ottoAsked },
            Declined to { turn -> declines(turn.userSaid) },
        )

        fun of(turn: FeedbackTurn): FeedbackRefusal? = turnRules.firstOrNull { (_, holds) -> holds(turn) }?.first

        private fun declines(said: String?): Boolean {
            val words = said?.let(::spokenWords) ?: return false
            return declineLeads.any { lead -> words.take(lead.size) == lead }
        }
    }
}
