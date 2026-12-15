package app.otto.voice

sealed interface Forgetting {
    data class Forgot(val undo: Forgotten) : Forgetting

    data object NothingThere : Forgetting

    data object Failed : Forgetting
}
