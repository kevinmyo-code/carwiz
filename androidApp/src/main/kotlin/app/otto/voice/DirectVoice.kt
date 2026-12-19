package app.otto.voice

import app.otto.backend.BackendAlertLedger
import app.otto.backend.BackendTalkLedger
import app.otto.backend.BackendVoiceKeys
import app.otto.backend.Http
import app.otto.bedrock.BedrockKey
import app.otto.bedrock.BedrockKeys
import app.otto.bedrock.BedrockLanguageModel
import app.otto.bedrock.ConverseRequest
import app.otto.bedrock.OkHttpConverseStream
import app.otto.cartesia.CartesiaSpeechToText
import app.otto.cartesia.CartesiaTextToSpeech
import app.otto.cartesia.CartesiaTokens
import app.otto.cartesia.CartesiaWire
import app.otto.cartesia.InkWire
import app.otto.cartesia.OkHttpCartesiaSockets
import app.otto.cartesia.SonicWire
import app.otto.gemini.GeminiLiveVoice
import app.otto.gemini.LiveVoiceWire
import app.otto.gemini.OkHttpLiveSockets
import app.otto.gemini.TokenLiveSockets
import java.util.concurrent.TimeUnit
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient

class DirectVoice(private val backend: Http, private val backendUrl: String, private val http: OkHttpClient) {
    private val keys = BackendVoiceKeys(backend, backendUrl)
    private val sockets by lazy { http.newBuilder().readTimeout(0, TimeUnit.SECONDS).pingInterval(PING_EVERY_S, TimeUnit.SECONDS).build() }
    private val cartesia = CartesiaTokens { keys.current().cartesiaToken }
    private val bedrock = BedrockKeys { keys.bedrock().let { BedrockKey(it.key, it.region) } }
    val alertCap = AlertCap(BackendAlertLedger(backend, backendUrl), CoroutineScope(SupervisorJob() + Dispatchers.IO))

    fun speechToText(log: VoiceLog, scope: CoroutineScope): SpeechToText =
        CartesiaSpeechToText(OkHttpCartesiaSockets(sockets, CartesiaWire.SPEECH_TO_TEXT, log), cartesia, scope, log)

    fun model(log: VoiceLog): LanguageModel = BedrockLanguageModel(OkHttpConverseStream(http), bedrock, TimeSource.Monotonic, log)

    fun preconnect(log: VoiceLog): SpeechPreconnect = SpeechPreconnect {
        model(log).warmUp()
        Preconnect.Warmed
    }

    fun speechToSpeech(log: VoiceLog, scope: CoroutineScope): SpeechToSpeech {
        val live = OkHttpLiveSockets(sockets, log)
        return GeminiLiveVoice(TokenLiveSockets({ keys.geminiVoice() }, scope, live::open), log)
    }

    fun talkLedger(log: VoiceLog, scope: CoroutineScope): TalkLedger = BackendTalkLedger(backend, backendUrl, scope, log)

    fun textToSpeech(log: VoiceLog): TextToSpeech =
        CartesiaTextToSpeech(OkHttpCartesiaSockets(sockets, CartesiaWire.TEXT_TO_SPEECH, log), cartesia, log)

    companion object {
        private const val PING_EVERY_S = 20L

        val CLIPS = ClipSet.Sonic

        val VENDORS =
            "voice vendors stt=${InkWire.MODEL} model=${ConverseRequest.MODEL} model_route=bedrock tts=${SonicWire.MODEL} route=direct fixed_clips=${CLIPS.name.lowercase()}"

        val LIVE_VENDORS = "voice vendors speech_to_speech=${LiveVoiceWire.MODEL} voice=${LiveVoiceWire.VOICE} route=direct fixed_clips=${CLIPS.name.lowercase()}"
    }
}
