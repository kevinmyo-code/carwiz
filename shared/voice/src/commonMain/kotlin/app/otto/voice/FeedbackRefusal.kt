package app.otto.voice

enum class FeedbackRefusal(val wire: String, val told: String) {
    NotValid("not_valid", "Not read back: type must be suggestion or problem, and summary must say what the user wants the team to know."),
    NoWords("no_words", "Not read back: the user said nothing on this turn to send. Ask them what they would like to tell the team."),
    TurnCapReached("turn_cap", "Not read back: one summary is already waiting for the user's answer. Say nothing more about it."),
}
