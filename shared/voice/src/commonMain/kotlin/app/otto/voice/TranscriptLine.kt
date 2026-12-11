package app.otto.voice

data class TranscriptLine(val who: Who, val text: String) {
    enum class Who {
        User,
        Otto,
    }
}
