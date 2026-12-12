package app.otto.voice

import kotlin.time.Duration

fun List<TranscriptLine>.untimed(): List<TranscriptLine> = map { it.copy(at = Duration.ZERO) }
