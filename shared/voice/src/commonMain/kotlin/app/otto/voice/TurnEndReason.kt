package app.otto.voice

enum class TurnEndReason(val wire: String) {
    Base("base"),
    Extended("extended"),
    Cap("cap"),
    Fallback("fallback"),
    Finished("finished"),
    Early("early"),
    Short("short"),
    Muted("muted"),
    Injected("injected"),
}
