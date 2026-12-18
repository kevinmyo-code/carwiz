package app.otto.voice

import app.otto.backend.BackendTalkLedger
import app.otto.backend.BackendVoiceKeys
import app.otto.backend.Http
import app.otto.cartesia.CartesiaSpeechToText
import app.otto.cartesia.CartesiaTextToSpeech
import app.otto.cartesia.CartesiaTokens
import app.otto.cartesia.CartesiaWire
import app.otto.cartesia.InkWire
import app.otto.cartesia.OkHttpCartesiaSockets
import app.otto.cartesia.SonicWire
import app.otto.gemini.GeminiLanguageModel
import app.otto.gemini.GeminiTextRequest
import app.otto.gemini.OkHttpGeminiStream
import app.otto.gemini.VertexRoute
import app.otto.gemini.VertexToken
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient

class DirectVoice(private val backend: Http, private val backendUrl: String, private val http: OkHttpClient) {
    private val keys = BackendVoiceKeys(backend, backendUrl)
    private val sockets by lazy { http.newBuilder().readTimeout(0, TimeUnit.SECONDS).pingInterval(PING_EVERY_S, TimeUnit.SECONDS).build() }
    private val cartesia = CartesiaTokens { keys.current().cartesiaToken }
    private val vertex = VertexRoute { keys.current().let { VertexToken(it.vertexToken, it.vertexProject, it.vertexRegion) } }

    fun speechToText(log: VoiceLog, scope: CoroutineScope): SpeechToText =
        CartesiaSpeechToText(OkHttpCartesiaSockets(sockets, CartesiaWire.SPEECH_TO_TEXT, log), cartesia, scope, log)

    fun model(log: VoiceLog): LanguageModel = GeminiLanguageModel(OkHttpGeminiStream(http, vertex, log))

    fun talkLedger(log: VoiceLog, scope: CoroutineScope): TalkLedger = BackendTalkLedger(backend, backendUrl, scope, log)

    fun textToSpeech(log: VoiceLog): TextToSpeech = CartesiaTextToSpeech(OkHttpCartesiaSockets(sockets, CartesiaWire.TEXT_TO_SPEECH, log), cartesia, log)

    companion object {
        const val VENDORS = "voice vendors stt=${InkWire.MODEL} model=${GeminiTextRequest.MODEL} model_route=vertex tts=${SonicWire.MODEL} route=direct fixed_clips=gemini"
        private const val PING_EVERY_S = 20L
    }
}
