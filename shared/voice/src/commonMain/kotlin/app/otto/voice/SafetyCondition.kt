package app.otto.voice

internal enum class SafetyCondition(vararg patterns: String) {
    PullOver("pull\\w* over"),
    StopDriving("stop driving"),
    Overheating("overheat\\w*", "running hot", "coolant temp\\w*"),
    OilPressure("oil pressure"),
    Brakes("brak(e|es|ing)\\b(?!\\s+(lights?|pads?)\\b)"),
    FlashingLight("(flash|blink)(ing|es|s)?\\b.*\\blights?|\\blights?\\b.*\\b(flash|blink)(ing|es|s)?"),
    Smoke("smok(e|es|ing)"),
    Fire("fires?", "fuel (leak|smell)s?", "smells? of fuel", "leaking (fuel|gas)"),
    ;

    private val words = patterns.map { Regex("\\b($it)\\b", RegexOption.IGNORE_CASE) }

    companion object {
        fun namedIn(sentence: String): Boolean = entries.any { condition -> condition.words.any { it.containsMatchIn(sentence) } }
    }
}
