package app.otto.voice

data class TranscriptLine(val who: Who, val text: String, val photo: Photo? = null) {
    enum class Who {
        User,
        Otto,
    }
}
