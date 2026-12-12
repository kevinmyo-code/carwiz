package app.otto.voice

import app.otto.BuildConfig
import app.otto.voice.demo.DemoLanguageModel
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.NothingRemembered
import app.otto.voice.demo.PlaceholderClips
import app.otto.voice.demo.SilentTextToSpeech
import app.otto.voice.gemini.GeminiLanguageModel
import app.otto.voice.gemini.GeminiSpeechToText
import app.otto.voice.gemini.GeminiSpeechWire
import app.otto.voice.gemini.GeminiTextRequest
import app.otto.voice.gemini.GeminiTextToSpeech
import app.otto.voice.gemini.LiveTranscribeWire
import app.otto.voice.gemini.OkHttpGeminiStream
import app.otto.voice.gemini.OkHttpLiveSockets
import app.otto.voice.onnx.SileroVoiceActivity
import app.otto.voice.onnx.SmartTurnEnd
import app.otto.voice.onnx.TurnModels
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

object VendorWiring {
    private const val CONNECT_TIMEOUT_S = 10L
    private const val READ_TIMEOUT_S = 30L
    private val key = BuildConfig.GEMINI_API_KEY

    val demoVoice: Boolean = key.isBlank()

    private val http by lazy {
        OkHttpClient.Builder().connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS).readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS).build()
    }
    private val sockets by lazy { http.newBuilder().readTimeout(0, TimeUnit.SECONDS).build() }

    fun vendors(log: VoiceLog, turnModels: TurnModels): VoiceVendors {
        log.write("turn models vad=${TurnModels.SILERO} turn_end=${TurnModels.SMART_TURN}")
        if (demoVoice) {
            log.write("DEMO VOICE: this build has no GEMINI_API_KEY, so Otto hears and speaks through the demo vendors")
            return voices(DemoSpeechToText(), DemoLanguageModel(), SilentTextToSpeech(), turnModels)
        }
        log.write("voice vendors stt=${LiveTranscribeWire.MODEL} model=${GeminiTextRequest.MODEL} tts=${GeminiSpeechWire.MODEL}")
        val gemini = OkHttpGeminiStream(http, key)
        return voices(GeminiSpeechToText(OkHttpLiveSockets(sockets, key)), GeminiLanguageModel(gemini), GeminiTextToSpeech(gemini), turnModels)
    }

    private fun voices(speechToText: SpeechToText, model: LanguageModel, textToSpeech: TextToSpeech, turnModels: TurnModels) = VoiceVendors(
        speechToText = speechToText,
        model = model,
        textToSpeech = textToSpeech,
        voiceActivity = SileroVoiceActivity(turnModels.silero),
        turnEndModel = SmartTurnEnd(turnModels.smartTurn),
    )

    val clips: ClipLibrary = PlaceholderClips

    val clipSounds: ClipSounds = PlaceholderClips

    val memory: Memory = NothingRemembered
}
