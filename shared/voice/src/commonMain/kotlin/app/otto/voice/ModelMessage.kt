package app.otto.voice

sealed interface ModelMessage {
    sealed interface FromUser : ModelMessage

    data class UserSaid(val text: String) : FromUser

    data class UserShowed(val photo: Photo) : FromUser

    data class AppNoticed(val text: String) : FromUser {
        companion object {
            val bluetoothAllowed = AppNoticed(SetupReport.PERMISSION_ALLOWED)
        }
    }

    data class AppRan(val text: String) : ModelMessage

    data class OttoSaid(val text: String) : ModelMessage

    data class ToolCalled(val call: ModelEvent.ToolCall) : ModelMessage

    data class ToolAnswered(val tool: String, val result: String, val told: String? = null) : ModelMessage
}
