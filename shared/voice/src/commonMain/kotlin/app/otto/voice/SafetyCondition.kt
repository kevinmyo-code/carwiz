package app.otto.voice

internal enum class SafetyCondition(vararg patterns: String) {
    PullOver("pull\\w* (over|off|to the side)"),
    StopDriving("stop (driving|the car)", "(don't|do not|never|shouldn't|can't|wouldn't) ((be|keep) driving|drive)"),
    NotSafe("(not|isn't)( \\w+)? safe", "unsafe", "dangerous"),
    Tow("(get|have) it towed", "needs? a tow", "call a tow", "tow trucks?"),
    Overheating("overheat\\w*", "running hot", "coolant temp\\w*"),
    OilPressure("oil pressure"),
    Brakes("brak(e|es|ing)\\b(?!\\s+(lights?|pads?)\\b)"),
    FlashingLight("(flash|blink)(ing|es|s)?\\b.*\\blights?|\\blights?\\b.*\\b(flash|blink)(ing|es|s)?"),
    Smoke("smok(e|es|ing)"),
    Fire("fires?", "fuel (leak|smell)s?", "smells? of fuel", "leaking (fuel|gas)"),
    Burns("scald\\w*", "burn (you|yourself)"),
    BadAir("carbon monoxide", "fumes"),
    HighVoltage("high[- ]voltage", "electric shocks?", "electrocut\\w*"),
    Airbag("air ?bags?"),
    LiftedCar("jack ?stands?"),
    ;

    private val words = patterns.map { Regex("\\b($it)\\b", RegexOption.IGNORE_CASE) }

    companion object {
        fun namedIn(said: String): Boolean {
            val plain = said.replace('\u2019', '\'')
            return entries.any { condition -> condition.words.any { it.containsMatchIn(plain) } }
        }
    }
}
