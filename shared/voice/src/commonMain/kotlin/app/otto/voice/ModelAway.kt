package app.otto.voice

class ModelAway(val why: String, val until: Until, cause: Throwable? = null) : Exception("the model is away: $why", cause) {
    enum class Until(val wire: String) { ThisReply("reply"), TheCall("call") }
}
