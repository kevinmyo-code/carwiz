package app.otto.ios

import app.otto.backend.BackendVoiceKeys
import app.otto.bedrock.BedrockCallDistiller
import app.otto.bedrock.BedrockKey
import app.otto.bedrock.BedrockKeys
import app.otto.bedrock.BedrockLanguageModel
import app.otto.bedrock.ConverseRequest
import app.otto.cartesia.CartesiaSpeechToText
import app.otto.cartesia.CartesiaTextToSpeech
import app.otto.cartesia.CartesiaTokens
import app.otto.cartesia.CartesiaWire
import app.otto.cartesia.InkWire
import app.otto.cartesia.SonicWire
import app.otto.voice.AlertCap
import app.otto.voice.CallDistiller
import app.otto.voice.ClipSet
import app.otto.voice.LanguageModel
import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect
import app.otto.voice.TalkLedger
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
    private val bedrock = object : BedrockKeys {
        override suspend fun current(): BedrockKey = keys.bedrock().let { BedrockKey(it.key, it.region) }

        override suspend fun region(): String = keys.bedrockRegion()
    }

    fun vendors(talk: TalkLedger, alerts: AlertCap, turn: TurnModels, calls: CoroutineScope, callLog: VoiceLog): VoiceVendors {
        callLog.write(VENDORS)
        return VoiceVendors(
            CartesiaSpeechToText(FoundationCartesiaSockets(http, CartesiaWire.SPEECH_TO_TEXT, callLog), cartesia, calls, callLog),
            model(callLog),
            CartesiaTextToSpeech(FoundationCartesiaSockets(http, CartesiaWire.TEXT_TO_SPEECH, callLog), cartesia, callLog),
            SileroVoiceActivity(turn.silero),
            SmartTurnEnd(turn.smartTurn),
            NoConsultant,
            NoFeedbackBox,
            talkLedger = talk,
            alertCap = alerts,
            clips = CLIPS,
        )
    }

    fun preconnect(): SpeechPreconnect = SpeechPreconnect {
        model(log).warmUp()
        Preconnect.Warmed
    }

    fun distiller(): CallDistiller = BedrockCallDistiller(FoundationConverseStream(http), bedrock, log)

    private fun model(log: VoiceLog): LanguageModel = BedrockLanguageModel(FoundationConverseStream(http), bedrock, TimeSource.Monotonic, log)

    private companion object {
        val CLIPS = ClipSet.Sonic
        val VENDORS =
            "voice vendors stt=${InkWire.MODEL} model=${ConverseRequest.MODEL} model_route=bedrock tts=${SonicWire.MODEL} route=direct fixed_clips=${CLIPS.name.lowercase()}"
    }
}
