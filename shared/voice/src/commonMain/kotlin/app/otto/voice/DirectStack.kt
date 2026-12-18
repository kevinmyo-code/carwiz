package app.otto.voice

enum class DirectEars { Cartesia, Gemini }

enum class DirectBrain { GeminiOnVertex, GemmaOnBedrock }

enum class DirectSpeaker(val clips: ClipSet) {
    Cartesia(ClipSet.Sonic),
    Gemini(ClipSet.Gemini),
}

enum class DirectStack(val saved: String, val ears: DirectEars, val brain: DirectBrain, val speaker: DirectSpeaker) {
    AllGemini("gemini", DirectEars.Gemini, DirectBrain.GeminiOnVertex, DirectSpeaker.Gemini),
    GeminiWithCartesia("vertex", DirectEars.Cartesia, DirectBrain.GeminiOnVertex, DirectSpeaker.Cartesia),
    GemmaWithCartesia("bedrock", DirectEars.Cartesia, DirectBrain.GemmaOnBedrock, DirectSpeaker.Cartesia),
    GemmaWithGeminiVoice("bedrock_gemini_voice", DirectEars.Cartesia, DirectBrain.GemmaOnBedrock, DirectSpeaker.Gemini),
    ;

    val clips: ClipSet get() = speaker.clips

    companion object {
        val NEW_INSTALL = AllGemini

        fun ofSaved(saved: String?): DirectStack = entries.firstOrNull { it.saved == saved } ?: NEW_INSTALL
    }
}
