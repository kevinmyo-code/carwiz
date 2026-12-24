package app.otto.voice

sealed interface ConsultReply {
    data class Answered(val answer: String, val reused: Boolean, val pages: List<WebPage> = emptyList()) : ConsultReply {
        init {
            require(answer.isNotBlank()) { "a consult answer is never blank: a blank answer is ConsultReply.Failed" }
        }
    }

    data object DailyCapReached : ConsultReply

    data object StillRunning : ConsultReply

    data class Failed(val reason: String) : ConsultReply
}
