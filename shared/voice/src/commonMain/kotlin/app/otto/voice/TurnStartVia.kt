package app.otto.voice

enum class TurnStartVia(val wire: String) {
    Vad("vad"),
    Gate("gate"),
    Injected("injected"),
}
