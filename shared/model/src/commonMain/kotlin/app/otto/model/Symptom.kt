package app.otto.model

enum class Symptom(val wire: String, val said: String, val pointedAt: String) {
    Leak("leak", "a leak", "that leak"),
    Smell("smell", "a smell", "that smell"),
    Noise("noise", "a noise", "that noise"),
    Vibration("vibration", "a vibration", "that vibration"),
    Overheating("overheating", "overheating", "the overheating"),
    Starting("starting", "trouble starting", "the trouble starting"),
    Other("other", "another problem", "it"),
    ;

    companion object {
        fun ofWire(wire: String): Symptom? = entries.firstOrNull { it.wire == wire }
    }
}
