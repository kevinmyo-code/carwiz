package app.otto.ios

import app.otto.backend.BackendVoiceKeys
import app.otto.bedrock.BedrockKey
import app.otto.bedrock.BedrockKeys
import app.otto.bedrock.BedrockLanguageModel
import app.otto.bedrock.ChatRequest
import app.otto.cartesia.CartesiaSpeechToText
import app.otto.cartesia.CartesiaTextToSpeech
import app.otto.cartesia.CartesiaTokens
import app.otto.cartesia.CartesiaWire
import app.otto.cartesia.InkWire
import app.otto.cartesia.SonicWire
import app.otto.gemini.GeminiLanguageModel
import app.otto.gemini.GeminiTextRequest
import app.otto.gemini.VertexRoute
import app.otto.gemini.VertexToken
import app.otto.voice.ClipSet
import app.otto.voice.DirectBrain
import app.otto.voice.LanguageModel
import app.otto.voice.LoudnessVoiceActivity
import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect
import app.otto.voice.TalkLedger
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope

internal class PhoneDirectVoice(private val http: FoundationHttp, private val keys: BackendVoiceKeys, private val log: VoiceLog) {
    private val cartesia = CartesiaTokens { keys.current().cartesiaToken }
    private val vertex = VertexRoute { keys.vertex().let { VertexToken(it.token, it.project, it.region) } }
    private val bedrock = BedrockKeys { keys.bedrock().let { BedrockKey(it.key, it.region) } }

    fun vendors(brain: DirectBrain, talk: TalkLedger, calls: CoroutineScope, callLog: VoiceLog): VoiceVendors {
        callLog.write("voice vendors stt=${InkWire.MODEL} model=${modelOf(brain)} model_route=${brain.saved} tts=${SonicWire.MODEL} route=direct fixed_clips=sonic")
        val speechToText = CartesiaSpeechToText(FoundationCartesiaSockets(http, CartesiaWire.SPEECH_TO_TEXT, callLog), cartesia, calls, callLog)
        val textToSpeech = CartesiaTextToSpeech(FoundationCartesiaSockets(http, CartesiaWire.TEXT_TO_SPEECH, callLog), cartesia, callLog)
        return VoiceVendors(speechToText, model(brain, callLog), textToSpeech, LoudnessVoiceActivity(), MissingTurnEndModel, NoConsultant, NoFeedbackBox, talk, ClipSet.Sonic)
    }

    fun preconnect(brain: DirectBrain): SpeechPreconnect = SpeechPreconnect {
        model(brain, log).warmUp()
        Preconnect.Warmed
    }

    private fun model(brain: DirectBrain, log: VoiceLog): LanguageModel = when (brain) {
        DirectBrain.GeminiOnVertex -> GeminiLanguageModel(FoundationGeminiStream(http, vertex, log))
        DirectBrain.GemmaOnBedrock -> BedrockLanguageModel(FoundationChatStream(http), bedrock, TimeSource.Monotonic, log)
    }

    private fun modelOf(brain: DirectBrain): String = when (brain) {
        DirectBrain.GeminiOnVertex -> GeminiTextRequest.MODEL
        DirectBrain.GemmaOnBedrock -> ChatRequest.MODEL
    }
}
