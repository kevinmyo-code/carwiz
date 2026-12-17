package app.otto.voice

enum class CutReason(val wire: String) {
    TurnStart("turn_start"),
    BargeIn("barge_in"),
    Typed("typed"),
    Hold("hold"),
    HangUp("hang_up"),
}
