package app.otto.cartesia

import app.otto.voice.AudioWindow
import app.otto.voice.ExpectedWords
import app.otto.voice.QueryEscape

object CartesiaWire {
    const val VERSION = "2026-08-14"
    const val SPEECH_TO_TEXT = "speech to text"
    const val TEXT_TO_SPEECH = "text to speech"
    private const val HOST = "wss://api.cartesia.ai"

    fun speechToTextUrl(token: String, expected: ExpectedWords): String =
        "$HOST/stt/websocket?model=${InkWire.MODEL}&encoding=pcm_s16le&sample_rate=${AudioWindow.SAMPLE_RATE_HZ}&${common(token)}${keyterms(expected)}"

    fun textToSpeechUrl(token: String): String = "$HOST/tts/websocket?${common(token)}"

    private fun common(token: String) = "cartesia_version=$VERSION&access_token=${QueryEscape.of(token)}"

    private fun keyterms(expected: ExpectedWords) = InkWire.keyterms(expected).joinToString("") { "&keyterm=${QueryEscape.of(it).replace("+", "%20")}" }
}
