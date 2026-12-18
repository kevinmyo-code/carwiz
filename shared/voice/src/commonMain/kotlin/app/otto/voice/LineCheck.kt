package app.otto.voice

sealed interface LineCheck {
    data object CarryOn : LineCheck

    data object AskStillThere : LineCheck

    data class HangUp(val goodbye: Goodbye) : LineCheck
}
