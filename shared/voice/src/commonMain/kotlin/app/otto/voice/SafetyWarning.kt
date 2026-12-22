package app.otto.voice

internal enum class SafetyWarning(vararg patterns: String) {
    DoNot("don't", "do not", "never"),
    TakeCare("careful(ly)?", "watch out", "make sure"),
    Burns("burn(s|ed)?", "scald(ing)?", "hot"),
    LetItCool("cool (down|off)"),
    LiftedCar("jack stands?"),
    BadAir("fumes", "carbon monoxide"),
    Electricity("shock", "high voltage"),
    Airbag("airbags?"),
    TurnItOff("(turn|shut|switch)( (it|the engine|the car|the ignition))? off"),
    ;

    private val words = patterns.map { Regex("\\b($it)\\b") }

    companion object {
        private val ABOUT_OTTO = Regex("\\bi (don't|do not|never)\\b")

        fun heardIn(sentence: String): Boolean {
            val told = UserCues.wordsOf(sentence).replace(ABOUT_OTTO, "i")
            return entries.any { warning -> warning.words.any { it.containsMatchIn(told) } }
        }
    }
}
