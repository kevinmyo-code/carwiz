package app.otto.voice

import kotlin.time.Duration

fun callTime(elapsed: Duration): String = "${elapsed.inWholeMinutes}:${(elapsed.inWholeSeconds % 60).toString().padStart(2, '0')}"
