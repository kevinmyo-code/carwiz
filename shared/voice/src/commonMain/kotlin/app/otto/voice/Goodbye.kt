package app.otto.voice

sealed interface Goodbye {
    val wire: String

    data object DailyLimit : Goodbye {
        override val wire: String = "daily_limit"
    }

    data class OutOfMinutes(val resetsAt: ResetHour?) : Goodbye {
        override val wire: String = "out_of_minutes"
    }

    data object OutOfMonth : Goodbye {
        override val wire: String = "out_of_month"
    }

    data object CannotTalk : Goodbye {
        override val wire: String = "cannot_talk"
    }

    data object Idle : Goodbye {
        override val wire: String = "idle"
    }

    data object LongCall : Goodbye {
        override val wire: String = "long_call"
    }
}
