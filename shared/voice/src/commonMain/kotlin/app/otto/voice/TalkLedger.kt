package app.otto.voice

import kotlin.time.Duration

fun interface TalkLedger {
    fun talked(call: String, talk: Duration)
}
