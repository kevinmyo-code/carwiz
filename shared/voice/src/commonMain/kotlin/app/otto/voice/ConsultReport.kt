package app.otto.voice

internal object ConsultReport {
    const val OFFER_IT =
        "Not run yet: the user did not ask for a deeper look. Offer one in one short question, saying it takes about ten seconds. " +
            "Call this tool again with accepted_offer true only if the user says yes on their next turn."

    fun of(reply: ConsultReply): String = when (reply) {
        is ConsultReply.Answered ->
            "Deeper look answer. Tell the user what it says in two to four short spoken sentences, as your own view, in the first person, " +
                "and keep its hedges and how sure it is: ${reply.answer}"
        ConsultReply.DailyCapReached ->
            "Not done: the deeper looks for today are used up. Tell the user you can take another deeper look tomorrow, and answer from the car facts you have."
        is ConsultReply.Failed ->
            "Failed: the deeper look gave no answer. Tell the user in one sentence that you could not finish the deeper look, " +
                "and do not guess what it would have said."
    }

    fun outcome(reply: ConsultReply): String = when (reply) {
        is ConsultReply.Answered -> "answered reused=${reply.reused}"
        ConsultReply.DailyCapReached -> "daily_cap"
        is ConsultReply.Failed -> "failed"
    }
}
