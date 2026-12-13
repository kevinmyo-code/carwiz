package app.otto.gemini

sealed interface LiveMessage {
    data object SetupComplete : LiveMessage

    data class Words(val interim: String?, val final: String?, val complete: Boolean) : LiveMessage

    data class Refused(val reason: String) : LiveMessage

    data class Unreadable(val kind: String) : LiveMessage
}
