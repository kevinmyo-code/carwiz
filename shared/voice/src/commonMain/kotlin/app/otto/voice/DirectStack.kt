package app.otto.voice

enum class DirectStack(val saved: String, val clips: ClipSet) {
    AllGemini("gemini", ClipSet.Gemini),
    GeminiWithCartesia("vertex", ClipSet.Sonic),
    GemmaWithCartesia("bedrock", ClipSet.Sonic),
    ;

    companion object {
        val NEW_INSTALL = AllGemini

        fun ofSaved(saved: String?): DirectStack = entries.firstOrNull { it.saved == saved } ?: NEW_INSTALL
    }
}
