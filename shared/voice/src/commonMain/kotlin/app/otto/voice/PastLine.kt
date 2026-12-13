package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration

sealed interface PastLine {
    val who: Who
    val at: Duration

    data class Said(override val who: Who, val text: String, override val at: Duration) : PastLine

    data class PhotoSent(override val at: Duration) : PastLine {
        override val who = Who.User
    }

    companion object {
        fun of(line: TranscriptLine): PastLine = if (line.photo != null) PhotoSent(line.at) else Said(line.who, line.text, line.at)
    }
}
