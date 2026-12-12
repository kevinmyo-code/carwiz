package app.otto.voice

enum class CallState(val over: Boolean) {
    PickingUp(over = false),
    Listening(over = false),
    Thinking(over = false),
    Speaking(over = false),
    Ended(over = true),
    Dropped(over = true),
}
