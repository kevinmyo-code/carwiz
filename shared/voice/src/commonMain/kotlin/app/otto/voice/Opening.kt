package app.otto.voice

sealed interface Opening {
    data class OttoAsks(val question: String) : Opening

    data class UserLeads(val car: String?) : Opening
}
