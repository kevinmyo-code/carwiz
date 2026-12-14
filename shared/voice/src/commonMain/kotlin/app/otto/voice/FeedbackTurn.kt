package app.otto.voice

data class FeedbackTurn(val ottoAsked: Boolean, val userSaid: String?, val userWords: List<String>)
