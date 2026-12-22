package app.otto.voice

sealed interface Opening {
    data class OttoAsks(val question: String) : Opening

    data class UserLeads(val car: String?, val name: String? = null, val followUp: String? = null) : Opening
}
