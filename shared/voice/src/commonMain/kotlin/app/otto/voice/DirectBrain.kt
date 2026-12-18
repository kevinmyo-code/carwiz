package app.otto.voice

enum class DirectBrain(val saved: String) {
    GeminiOnVertex("vertex"),
    GemmaOnBedrock("bedrock"),
    ;

    companion object {
        val NEW_INSTALL = GeminiOnVertex

        fun ofSaved(saved: String?): DirectBrain = entries.firstOrNull { it.saved == saved } ?: NEW_INSTALL
    }
}
