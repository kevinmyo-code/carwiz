package app.otto.voice

import kotlin.time.Duration.Companion.seconds

class ModelAway(val why: String, val until: Until, cause: Throwable? = null, val stop: AccountStop? = null) : Exception("the model is away: $why", cause) {
    enum class Until(val wire: String) { ThisReply("reply"), TheCall("call") }

    companion object {
        val PATIENCE = 3.seconds

        fun slow() = ModelAway("slow", Until.TheCall)
    }
}
