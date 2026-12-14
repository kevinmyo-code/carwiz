package app.otto.voice

class ToneGuard {
    private var judged = false
    private var demoted = false

    fun toneOf(sentence: String, tone: Tone): Tone {
        if (tone != Tone.Relaxed) return tone
        if (!judged) demoted = SafetyCondition.namedIn(sentence)
        judged = true
        return if (demoted) Tone.Advisor else tone
    }

    private enum class SafetyCondition(vararg words: String) {
        PullOver("pull over"),
        Overheating("overheat"),
        OilPressure("oil pressure"),
        Brakes("brake"),
        FlashingLight("flashing", "light"),
        ;

        private val starts = words.map { Regex("\\b$it", RegexOption.IGNORE_CASE) }

        companion object {
            fun namedIn(sentence: String): Boolean = entries.any { condition -> condition.starts.all { it.containsMatchIn(sentence) } }
        }
    }
}
