package app.otto.voice

enum class FillerSkip(val wire: String) {
    FirstText("first_text"),
    FirstAudio("first_audio"),
    Acked("acked"),
}
