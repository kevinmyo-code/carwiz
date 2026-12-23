package app.otto.voice

internal enum class SafetyCondition(vararg patterns: String) {
    PullOver("pull\\w* (over|off|to the side)"),
    StopDriving("stop (driving|the car)", "(don't|do not|never|shouldn't|can't|wouldn't) ((be|keep) driving|drive)"),
    NotSafe("(not|isn't)( \\w+)? safe", "unsafe", "dangerous"),
    Tow("(get|have) it towed", "needs? a tow", "call a tow", "tow trucks?"),
    Overheating("overheat\\w*", "running hot", "coolant temp\\w*", "(temp\\w*|gauge|needle)\\b.*\\bin(to)? the red"),
    OilPressure("oil (pressure|light)"),
    Brakes("brak(e|es|ing)\\b(?!\\s+(lights?|pads?)\\b)"),
    FlashingLight("(flash|blink)(ing|es|s)?\\b.*\\blights?|\\blights?\\b.*\\b(flash|blink)(ing|es|s)?"),
    Smoke("smok(e|es|ing)(?! tests?)"),
    Fire(
        "fires?(?! (away|(it|her|him|right) up))", "(fuel|gas|gasoline|petrol) (leak|smell)s?",
        "(smell|reek|stink)(s|ed|ing)?( (of|like))? (fuel|gas|gasoline|petrol)", "(leak|drip)(s|ing|ping)? (fuel|gas|gasoline|petrol)",
        "(fuel|gas|gasoline|petrol)( is|'s)? (leaking|dripping)", "burning smell", "(smell|reek|stink)(s|ed|ing)?( [\\w']+){0,2} burning",
    ),
    Burns("scald\\w*", "burn (you|yourself)"),
    BadAir("carbon monoxide", "fumes"),
    HighVoltage("high[- ]voltage", "electric shocks?", "electrocut\\w*"),
    Airbag("air ?bags?"),
    LostControl("steering( \\w+){0,2} (locked|locks|failed|quit)", "(can't|couldn't) steer"),
    LooseWheel(
        "wheels?( [\\w']+){0,3} (fell|falling|coming) off", "wheels? (just )?came off", "wheels?('s)?( (is|are|might|could|may|can|will|gonna|going|about|to|almost)){1,5} (come|fall) off",
        "wheel( \\w+)? wobbl\\w*", "loose (wheel|lug nut)s?", "lug nuts?( \\w+)? (loose|missing)",
    ),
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
