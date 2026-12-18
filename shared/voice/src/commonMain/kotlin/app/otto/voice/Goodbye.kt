package app.otto.voice

sealed interface Goodbye {
    val wire: String

    data object DailyLimit : Goodbye {
        override val wire: String = "daily_limit"
    }

    data class OutOfMinutes(val resetsAt: ResetHour?) : Goodbye {
        override val wire: String = "out_of_minutes"
    }

    data object Idle : Goodbye {
        override val wire: String = "idle"
    }

    data object LongCall : Goodbye {
        override val wire: String = "long_call"
    }
}
