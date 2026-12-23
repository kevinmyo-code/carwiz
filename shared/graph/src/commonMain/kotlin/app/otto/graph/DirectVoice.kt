package app.otto.graph

import app.otto.backend.AppCheck
import app.otto.backend.AppProver
import app.otto.backend.BackendAlertLedger
import app.otto.backend.BackendConsultant
import app.otto.backend.BackendFeedbackBox
import app.otto.backend.BackendTalkLedger
import app.otto.backend.BackendVoiceKeys
import app.otto.backend.Http
import app.otto.backend.Platform
import app.otto.bedrock.BedrockCallDistiller
import app.otto.bedrock.BedrockKey
import app.otto.bedrock.BedrockKeys
import app.otto.bedrock.BedrockLanguageModel
import app.otto.bedrock.BedrockRoute
import app.otto.bedrock.ConverseRequest
import app.otto.bedrock.ConverseStream
import app.otto.cartesia.CartesiaSockets
import app.otto.cartesia.CartesiaSpeechToText
import app.otto.cartesia.CartesiaTextToSpeech
import app.otto.cartesia.CartesiaTokens
import app.otto.cartesia.CartesiaWire
import app.otto.cartesia.InkWire
import app.otto.cartesia.SonicSpeaker
import app.otto.cartesia.SonicWire
import app.otto.voice.AlertCap
import app.otto.voice.CallDistiller
import app.otto.voice.FeedbackBox
import app.otto.voice.LanguageModel
import app.otto.voice.OttoVoice
import app.otto.voice.Preconnect
import app.otto.voice.SpeechPreconnect
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voice.turn.SileroVoiceActivity
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import app.otto.voice.turn.TurnOneListener
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope

class AppBuild(val version: String, val platform: Platform)

class VendorLinks(val converse: ConverseStream, val cartesia: (what: String, log: VoiceLog) -> CartesiaSockets)

class DirectVoice(
    private val backend: Http,
    private val backendUrl: String,
    private val links: VendorLinks,
    private val app: AppBuild,
    private val work: CoroutineScope,
    prover: AppProver,
    appLog: VoiceLog,
) {
    private val keys = BackendVoiceKeys(backend, backendUrl, AppCheck(backend, backendUrl, app.platform, prover, work, appLog), work)
    private val cartesia = CartesiaTokens { keys.current().cartesiaToken }
    private val bedrock = object : BedrockKeys {
        override suspend fun current(): BedrockKey = keys.bedrock().let { BedrockKey(it.key, it.region) }

        override suspend fun region(): String = keys.bedrockRegion()
    }
    private val alertCap = AlertCap(BackendAlertLedger(backend, backendUrl), work)

    val feedback: FeedbackBox = BackendFeedbackBox(backend, backendUrl, app.version, app.platform)

    fun vendors(turn: TurnModels, voice: () -> OttoVoice, log: VoiceLog): VoiceVendors {
        log.write("$VENDORS voice=${voice().key}")
        return VoiceVendors(
            speechToText = CartesiaSpeechToText(links.cartesia(CartesiaWire.SPEECH_TO_TEXT, log), cartesia, work, log),
            model = model(log),
            textToSpeech = CartesiaTextToSpeech(links.cartesia(CartesiaWire.TEXT_TO_SPEECH, log), cartesia, log) { speakerOf(voice()) },
            voiceActivity = SileroVoiceActivity(turn.silero),
            turnEndModel = SmartTurnEnd(turn.smartTurn),
            consultant = BackendConsultant(backend, backendUrl),
            feedback = feedback,
            talkLedger = BackendTalkLedger(backend, backendUrl, work, log),
            alertCap = alertCap,
            turnListener = TurnOneListener(turn.turnOne),
            voice = voice,
        )
    }

    fun preconnect(agreedToAi: () -> Boolean): SpeechPreconnect = SpeechPreconnect {
        val bedrockRegion = keys.regionWithoutAKey()
        if (agreedToAi()) {
            links.converse.preconnect(BedrockRoute.host(bedrockRegion))
            Preconnect.Warmed
        } else {
            Preconnect.Skipped(NO_AI_CONSENT)
        }
    }

    fun distiller(log: VoiceLog): CallDistiller = BedrockCallDistiller(links.converse, bedrock, log)

    private fun speakerOf(voice: OttoVoice): SonicSpeaker = checkNotNull(SonicSpeaker.of(voice)) { "the ${voice.key} voice has no Cartesia voice yet" }

    private fun model(log: VoiceLog): LanguageModel = BedrockLanguageModel(links.converse, bedrock, TimeSource.Monotonic, log)

    private companion object {
        const val NO_AI_CONSENT = "no_ai_consent"
        val VENDORS =
            "voice vendors stt=${InkWire.MODEL} model=${ConverseRequest.MODEL} model_route=bedrock tts=${SonicWire.MODEL} route=direct"
    }
}
