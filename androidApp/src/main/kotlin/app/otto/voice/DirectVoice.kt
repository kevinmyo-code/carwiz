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
import app.otto.gemini.GeminiLiveTokens
import app.otto.gemini.GeminiSpeechToText
import app.otto.gemini.GeminiSpeechWire
import app.otto.gemini.GeminiTextRequest
import app.otto.gemini.GeminiTextToSpeech
import app.otto.gemini.LiveTranscribeWire
import app.otto.gemini.OkHttpGeminiStream
import app.otto.gemini.OkHttpLiveSockets
import app.otto.gemini.TokenLiveSockets
import app.otto.gemini.VertexRoute
import app.otto.gemini.VertexToken
import app.otto.gemini.VertexTokens
import java.util.concurrent.TimeUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import okhttp3.OkHttpClient

class DirectVoice(private val backend: Http, private val backendUrl: String, private val http: OkHttpClient) {
    private val keys = BackendVoiceKeys(backend, backendUrl)
    private val sockets by lazy { http.newBuilder().readTimeout(0, TimeUnit.SECONDS).pingInterval(PING_EVERY_S, TimeUnit.SECONDS).build() }
    private val liveSockets by lazy {
        http.newBuilder().readTimeout(0, TimeUnit.SECONDS).pingInterval(LiveTranscribeWire.PING_EVERY.inWholeSeconds, TimeUnit.SECONDS).build()
    }
    private val cartesia = CartesiaTokens { keys.current().cartesiaToken }
    private val vertexTokens = VertexTokens { keys.vertex().let { VertexToken(it.token, it.project, it.region) } }
    private val vertex = VertexRoute(tokens = vertexTokens)
    private val vertexSpeech = VertexRoute(GeminiSpeechWire.VERTEX_LOCATION, vertexTokens)
    private val geminiLive = GeminiLiveTokens { keys.geminiLive() }
    private val bedrock = BedrockKeys { keys.bedrock().let { BedrockKey(it.key, it.region) } }

    fun speechToText(stack: DirectStack, log: VoiceLog, scope: CoroutineScope): SpeechToText = when (stack.ears) {
        DirectEars.Gemini ->
            GeminiSpeechToText(TokenLiveSockets(geminiLive, scope, OkHttpLiveSockets(liveSockets, log)::open), scope, TimeSource.Monotonic, log)
        DirectEars.Cartesia ->
            CartesiaSpeechToText(OkHttpCartesiaSockets(sockets, CartesiaWire.SPEECH_TO_TEXT, log), cartesia, scope, log)
    }

    fun model(stack: DirectStack, log: VoiceLog): LanguageModel = when (stack.brain) {
        DirectBrain.GeminiOnVertex -> GeminiLanguageModel(OkHttpGeminiStream(http, vertex, log))
        DirectBrain.GemmaOnBedrock -> BedrockLanguageModel(OkHttpChatStream(http), bedrock, TimeSource.Monotonic, log)
    }

    fun preconnect(stack: DirectStack, log: VoiceLog): SpeechPreconnect = SpeechPreconnect {
        model(stack, log).warmUp()
        Preconnect.Warmed
    }

    fun talkLedger(log: VoiceLog, scope: CoroutineScope): TalkLedger = BackendTalkLedger(backend, backendUrl, scope, log)

    fun textToSpeech(stack: DirectStack, log: VoiceLog, scope: CoroutineScope): TextToSpeech = when (stack.speaker) {
        DirectSpeaker.Gemini -> GeminiTextToSpeech(OkHttpGeminiStream(http, vertexSpeech, log), scope, log)
        DirectSpeaker.Cartesia ->
            CartesiaTextToSpeech(OkHttpCartesiaSockets(sockets, CartesiaWire.TEXT_TO_SPEECH, log), cartesia, log)
    }

    companion object {
        private const val PING_EVERY_S = 20L
        private const val VERTEX = "vertex"
        private const val BEDROCK = "bedrock"

        fun vendors(stack: DirectStack): String {
            val stt = when (stack.ears) {
                DirectEars.Gemini -> LiveTranscribeWire.MODEL
                DirectEars.Cartesia -> InkWire.MODEL
            }
            val (model, modelRoute) = when (stack.brain) {
                DirectBrain.GeminiOnVertex -> GeminiTextRequest.MODEL to VERTEX
                DirectBrain.GemmaOnBedrock -> ChatRequest.MODEL to BEDROCK
            }
            val tts = when (stack.speaker) {
                DirectSpeaker.Gemini -> GeminiSpeechWire.MODEL
                DirectSpeaker.Cartesia -> SonicWire.MODEL
            }
            return "voice vendors stt=$stt model=$model model_route=$modelRoute tts=$tts route=direct fixed_clips=${stack.clips.name.lowercase()}"
        }
    }
}
