package app.otto.voice

enum class DirectBrain(val saved: String) {
    GemmaOnBedrock("bedrock"),
    GeminiOnVertex("vertex"),
    ;

    companion object {
        val NEW_INSTALL = GemmaOnBedrock

        fun ofSaved(saved: String?): DirectBrain = entries.firstOrNull { it.saved == saved } ?: NEW_INSTALL
    }
}
