package app.otto.voice

data class CueRead(val cue: UserCue, val source: CueSource)

enum class CueSource(val wire: String) {
    Words("words"),
    History("history"),
}
