package app.otto.voice

class ToneGuard {
    var dropped = false
        private set

    fun toneOf(sentence: String, tone: Tone): Tone {
        if (!tone.light) return tone
        if (!dropped) dropped = SafetyCondition.namedIn(sentence)
        return if (dropped) Tone.Advisor else tone
    }
}
