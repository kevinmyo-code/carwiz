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
import app.otto.gemini.GeminiLiveTokens
import app.otto.gemini.GeminiSpeechToText
import app.otto.gemini.GeminiSpeechWire
import app.otto.gemini.GeminiTextRequest
import app.otto.gemini.GeminiTextToSpeech
import app.otto.gemini.LiveTranscribeWire
import app.otto.gemini.TokenLiveSockets
import app.otto.gemini.VertexRoute
import app.otto.gemini.VertexToken
import app.otto.gemini.VertexTokens
import app.otto.voice.DirectStack
import app.otto.voice.LanguageModel
import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect
import app.otto.voice.SpeechToText
import app.otto.voice.TalkLedger
import app.otto.voice.TextToSpeech
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import app.otto.voice.turn.SileroVoiceActivity
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope

internal class PhoneDirectVoice(private val http: FoundationHttp, private val keys: BackendVoiceKeys, private val log: VoiceLog) {
    private val cartesia = CartesiaTokens { keys.current().cartesiaToken }
    private val vertexTokens = VertexTokens { keys.vertex().let { VertexToken(it.token, it.project, it.region) } }
    private val vertex = VertexRoute(tokens = vertexTokens)
    private val vertexSpeech = VertexRoute(GeminiSpeechWire.VERTEX_LOCATION, vertexTokens)
    private val geminiLive = GeminiLiveTokens { keys.geminiLive() }
    private val bedrock = BedrockKeys { keys.bedrock().let { BedrockKey(it.key, it.region) } }

    fun vendors(stack: DirectStack, talk: TalkLedger, turn: TurnModels, calls: CoroutineScope, callLog: VoiceLog): VoiceVendors {
        callLog.write(vendorsLine(stack))
        return VoiceVendors(speechToText(stack, calls, callLog), model(stack, callLog), textToSpeech(stack, calls, callLog), SileroVoiceActivity(turn.silero), SmartTurnEnd(turn.smartTurn), NoConsultant, NoFeedbackBox, talk, stack.clips)
    }

    fun preconnect(stack: DirectStack): SpeechPreconnect = SpeechPreconnect {
        model(stack, log).warmUp()
        Preconnect.Warmed
    }

    private fun speechToText(stack: DirectStack, calls: CoroutineScope, log: VoiceLog): SpeechToText = when (stack) {
        DirectStack.AllGemini ->
            GeminiSpeechToText(TokenLiveSockets(geminiLive, calls, FoundationLiveSockets(http, log)::direct), calls, TimeSource.Monotonic, log)
        DirectStack.GeminiWithCartesia, DirectStack.GemmaWithCartesia ->
            CartesiaSpeechToText(FoundationCartesiaSockets(http, CartesiaWire.SPEECH_TO_TEXT, log), cartesia, calls, log)
    }

    private fun model(stack: DirectStack, log: VoiceLog): LanguageModel = when (stack) {
        DirectStack.AllGemini, DirectStack.GeminiWithCartesia -> GeminiLanguageModel(FoundationGeminiStream(http, vertex, log))
        DirectStack.GemmaWithCartesia -> BedrockLanguageModel(FoundationChatStream(http), bedrock, TimeSource.Monotonic, log)
    }

    private fun textToSpeech(stack: DirectStack, calls: CoroutineScope, log: VoiceLog): TextToSpeech = when (stack) {
        DirectStack.AllGemini -> GeminiTextToSpeech(FoundationGeminiStream(http, vertexSpeech, log), calls, log)
        DirectStack.GeminiWithCartesia, DirectStack.GemmaWithCartesia ->
            CartesiaTextToSpeech(FoundationCartesiaSockets(http, CartesiaWire.TEXT_TO_SPEECH, log), cartesia, log)
    }

    private fun vendorsLine(stack: DirectStack): String {
        val (stt, model, modelRoute, tts) = when (stack) {
            DirectStack.AllGemini -> listOf(LiveTranscribeWire.MODEL, GeminiTextRequest.MODEL, VERTEX, GeminiSpeechWire.MODEL)
            DirectStack.GeminiWithCartesia -> listOf(InkWire.MODEL, GeminiTextRequest.MODEL, VERTEX, SonicWire.MODEL)
            DirectStack.GemmaWithCartesia -> listOf(InkWire.MODEL, ChatRequest.MODEL, BEDROCK, SonicWire.MODEL)
        }
        return "voice vendors stt=$stt model=$model model_route=$modelRoute tts=$tts route=direct fixed_clips=${stack.clips.name.lowercase()}"
    }

    private companion object {
        const val VERTEX = "vertex"
        const val BEDROCK = "bedrock"
    }
}
