package app.otto.voice

sealed interface ModelMessage {
    sealed interface FromUser : ModelMessage

    data class UserSaid(val text: String) : FromUser

    data class UserShowed(val photo: Photo) : FromUser

    sealed interface AppNoticed : FromUser {
        val text: String

        data object BluetoothAllowed : AppNoticed {
            override val text = SetupReport.PERMISSION_ALLOWED
        }

        data class Drive(val alerts: List<CarAlert>) : AppNoticed {
            override val text get() = DriveNotice.text(alerts)
        }

        data object CarMoved : AppNoticed {
            override val text = MovedCarWords.NOTICE
        }

        data object ToolsBack : AppNoticed {
            override val text = ToolsBackNotice.UNPROMPTED
        }
    }

    data class AppRan(val text: String) : ModelMessage

    data class OttoSaid(val text: String) : ModelMessage

    data class ToolCalled(val call: ModelEvent.ToolCall) : ModelMessage

    data class ToolAnswered(val tool: String, val result: String, val told: String? = null) : ModelMessage {
        val note: String? get() = told?.let(OttoBrief::alreadyTold)
    }
}
