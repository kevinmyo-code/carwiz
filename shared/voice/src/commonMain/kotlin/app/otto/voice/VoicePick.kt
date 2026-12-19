package app.otto.voice

enum class VoicePick(val key: String) {
    Cascade("cascade"),
    GeminiLive("gemini_live"),
    ;

    companion object {
        val NEW_INSTALL = Cascade

        fun ofKey(key: String?): VoicePick = entries.firstOrNull { it.key == key } ?: NEW_INSTALL
    }
}
