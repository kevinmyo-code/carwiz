package app.otto.voice

sealed interface ApologyReason {
    val wire: String

    data class Vendor(val wait: VendorWait) : ApologyReason {
        override val wire: String get() = wait.wire
    }

    data object DailyLimit : ApologyReason {
        override val wire: String = "daily_limit"
    }
}
