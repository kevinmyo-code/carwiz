package app.otto.voice

internal enum class NodMeaning {
    GoesBy,
    WaitsForTheEnd,
    Answers,
    ;

    companion object {
        fun of(reply: OttoTalk?): NodMeaning {
            if (reply == null || !reply.resumable) return Answers
            val said = reply.count.takenIn
            return when {
                reply.hasAsked -> Answers
                said.isBlank() && !reply.answersTheUser -> Answers
                reply.active && !reply.count.written -> GoesBy
                said.length < reply.count.text.trimEnd().length -> GoesBy
                else -> WaitsForTheEnd
            }
        }

        private val OttoTalk.answersTheUser: Boolean
            get() = when (val turn = answering()) {
                is ModelMessage.UserSaid -> !SaidTurn(turn.text).onlyHesitates
                is ModelMessage.UserShowed -> true
                is ModelMessage.AppNoticed, null -> false
            }
    }
}
