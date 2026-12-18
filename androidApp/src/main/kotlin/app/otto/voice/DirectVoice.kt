package app.otto.voice

import app.otto.backend.BackendTalkLedger
import app.otto.backend.BackendVoiceKeys
import app.otto.backend.Http
import app.otto.bedrock.BedrockKey
import app.otto.bedrock.BedrockKeys
import app.otto.bedrock.BedrockLanguageModel
import app.otto.bedrock.ChatRequest
import app.otto.bedrock.OkHttpChatStream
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
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient

class DirectVoice(private val backend: Http, private val backendUrl: String, private val http: OkHttpClient) {
    private val keys = BackendVoiceKeys(backend, backendUrl)
    private val sockets by lazy { http.newBuilder().readTimeout(0, TimeUnit.SECONDS).pingInterval(PING_EVERY_S, TimeUnit.SECONDS).build() }
    private val cartesia = CartesiaTokens { keys.current().cartesiaToken }
    private val vertex = VertexRoute { keys.vertex().let { VertexToken(it.token, it.project, it.region) } }
    private val bedrock = BedrockKeys { keys.bedrock().let { BedrockKey(it.key, it.region) } }

    fun speechToText(log: VoiceLog, scope: CoroutineScope): SpeechToText =
        CartesiaSpeechToText(OkHttpCartesiaSockets(sockets, CartesiaWire.SPEECH_TO_TEXT, log), cartesia, scope, log)

    fun model(brain: DirectBrain, log: VoiceLog): LanguageModel = when (brain) {
        DirectBrain.GeminiOnVertex -> GeminiLanguageModel(OkHttpGeminiStream(http, vertex, log))
        DirectBrain.GemmaOnBedrock -> BedrockLanguageModel(OkHttpChatStream(http), bedrock, TimeSource.Monotonic, log)
    }

    fun preconnect(brain: DirectBrain, log: VoiceLog): SpeechPreconnect = SpeechPreconnect {
        model(brain, log).warmUp()
        Preconnect.Warmed
    }

    fun talkLedger(log: VoiceLog, scope: CoroutineScope): TalkLedger = BackendTalkLedger(backend, backendUrl, scope, log)

    fun textToSpeech(log: VoiceLog): TextToSpeech = CartesiaTextToSpeech(OkHttpCartesiaSockets(sockets, CartesiaWire.TEXT_TO_SPEECH, log), cartesia, log)

    companion object {
        private const val PING_EVERY_S = 20L

        fun vendors(brain: DirectBrain): String =
            "voice vendors stt=${InkWire.MODEL} model=${modelOf(brain)} model_route=${brain.saved} tts=${SonicWire.MODEL} route=direct fixed_clips=gemini"

        private fun modelOf(brain: DirectBrain): String = when (brain) {
            DirectBrain.GeminiOnVertex -> GeminiTextRequest.MODEL
            DirectBrain.GemmaOnBedrock -> ChatRequest.MODEL
        }
    }
}
