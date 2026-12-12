package app.otto.voice

import kotlin.time.Duration

data class TranscriptLine(val who: Who, val text: String, val photo: Photo? = null, val at: Duration = Duration.ZERO) {
    enum class Who {
        User,
        Otto,
    }
}
