package app.otto.voice

internal object ConsultReport {
    const val OFFER_IT =
        "Not run yet: the user did not ask for a deeper look. Offer one in one short question, saying it takes about ten seconds. " +
            "If the user answers on their next turn, call this tool again, and it checks whether they said yes."

    fun of(reply: ConsultReply): ToolOutcome = when (reply) {
        is ConsultReply.Answered -> ToolOutcome.Told(
            "Deeper look answer. Tell the user what it says in two to four short spoken sentences, as your own view, in the first person, " +
                "and keep its hedges and how sure it is: ${reply.answer}",
        )
        ConsultReply.DailyCapReached -> ToolOutcome.Told(
            "Not done: the deeper looks for today are used up. Tell the user you can take another deeper look tomorrow, and answer from the car facts you have.",
        )
        ConsultReply.StillRunning -> ToolOutcome.Told(
            "Not done: a deeper look at these same codes is still running from earlier in the call. Tell the user it should be ready if they ask again in a minute, and answer from the car facts you have.",
        )
        is ConsultReply.Failed -> ToolOutcome.Spoken(OttoBrief.DEEPER_LOOK_FAILED)
    }

    fun outcome(reply: ConsultReply): String = when (reply) {
        is ConsultReply.Answered -> "answered reused=${reply.reused}"
        ConsultReply.DailyCapReached -> "daily_cap"
        ConsultReply.StillRunning -> "still_running"
        is ConsultReply.Failed -> "failed"
    }
}
