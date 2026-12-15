package app.otto.voice

import kotlin.time.Instant

data class CallWording(val call: Instant, val text: String, val resolved: Instant?, val wordsChanged: Boolean, val stateChanged: Boolean)
