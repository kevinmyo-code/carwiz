package app.otto.gemini

import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect

class GeminiPreconnect(private val gemini: GeminiStream, private val installed: suspend () -> Boolean) : SpeechPreconnect {
    override suspend fun preconnect(): Preconnect {
        if (!installed()) return Preconnect.Skipped(NO_INSTALL_TOKEN)
        val status = gemini.warmUp()
        return if (status in OK) Preconnect.Warmed else Preconnect.Refused(status)
    }

    private companion object {
        const val NO_INSTALL_TOKEN = "no_install_token"
        val OK = 200..299
    }
}
