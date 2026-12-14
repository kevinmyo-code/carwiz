package app.otto.voice

data class ToneRead(val tone: Tone, val source: ToneSource)

enum class ToneSource(val wire: String) {
    Model("model"),
    Rule("rule"),
    Default("default"),
    Unknown("unknown"),
}
