package app.otto.voice

import kotlin.time.Duration

class RecordedTalk : TalkLedger {
    val reports = mutableListOf<Pair<String, Duration>>()

    override fun talked(call: String, talk: Duration) {
        reports += call to talk
    }
}
