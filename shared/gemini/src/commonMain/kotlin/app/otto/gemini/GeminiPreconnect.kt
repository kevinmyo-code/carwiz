package app.otto.gemini

import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect

class GeminiPreconnect(private val gemini: GeminiStream, private val installed: () -> Boolean) : SpeechPreconnect {
    override suspend fun preconnect(): Preconnect {
        if (!installed()) return Preconnect.Skipped(NO_INSTALL_TOKEN)
        gemini.warmUp()
        return Preconnect.Warmed
    }

    private companion object {
        const val NO_INSTALL_TOKEN = "no_install_token"
    }
}
