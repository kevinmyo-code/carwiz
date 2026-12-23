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
                '?' in said -> Answers
                said.isBlank() && !reply.answersAQuestion -> Answers
                reply.active && !reply.count.written -> GoesBy
                said.length < reply.count.text.trimEnd().length -> GoesBy
                else -> WaitsForTheEnd
            }
        }

        private val OttoTalk.answersAQuestion: Boolean
            get() = when (val turn = answering()) {
                is ModelMessage.UserSaid -> !NodWords.isNod(turn.text) && !SaidTurn(turn.text).onlyHesitates
                is ModelMessage.UserShowed -> true
                is ModelMessage.AppNoticed, null -> false
            }
    }
}
