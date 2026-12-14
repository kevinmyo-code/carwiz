package app.otto.voice

enum class CallState(val over: Boolean, val wire: String) {
    PickingUp(over = false, wire = "opening"),
    Listening(over = false, wire = "listening"),
    Thinking(over = false, wire = "thinking"),
    Speaking(over = false, wire = "speaking"),
    Ended(over = true, wire = "ended"),
    Dropped(over = true, wire = "dropped"),
}
