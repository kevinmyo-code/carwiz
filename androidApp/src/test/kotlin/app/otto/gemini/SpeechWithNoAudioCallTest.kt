package app.otto.gemini

import app.otto.ui.RecordingRouting
import app.otto.ui.RecordingSpeaker
import app.otto.ui.carTools
import app.otto.ui.fakeVendors
import app.otto.ui.noGuestReads
import app.otto.ui.rememberNothing
import app.otto.voice.AudioMode
import app.otto.voice.CallAudio
import app.otto.voice.CallLog
import app.otto.voice.Clip
import app.otto.voice.ClipKind
import app.otto.voice.ClipPicker
import app.otto.voice.LanguageModel
import app.otto.voice.Microphone
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import app.otto.voice.NoKnowledge
import app.otto.voice.OttoCall
import app.otto.voice.SseEvents
import app.otto.voice.TranscriptLine
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject

class SpeechWithNoAudioCallTest {
    private val log = mutableListOf<String>()
    private val speaker = RecordingSpeaker()

    @Test
    fun aGreetingTheVoiceSendsNoAudioForIsSkippedAndNeverShownOrLoggedAsHeard() = runTest {
        val call = startCall()
        advanceTimeBy(SETTLE_MS)
        assertEquals(emptyList(), call.transcript.value.filter { it.who == TranscriptLine.Who.Otto })
        assertEquals(listOf("opening_skipped wait=tts_first_audio"), log.filter { it.startsWith("opening_skipped") || it.startsWith("greeting_heard") })
    }

    @Test
    fun aReplyTheVoiceSendsNoAudioForGetsTheApologyInsteadOfSilence() = runTest {
        val call = startCall()
        advanceTimeBy(SETTLE_MS)
        call.type("What is wrong with my car?")
        advanceTimeBy(SETTLE_MS)
        assertEquals(listOf("apology_1"), speaker.clips.map { it.id }.filter { it.startsWith("apology") })
    }

    private fun TestScope.startCall(): OttoCall {
        val fakes = fakeVendors()
        val voice = GeminiTextToSpeech(SendsNoAudio, backgroundScope) {}
        val call = OttoCall(
            AudioMode.Speaker,
            CallAudio(Microphone { emptyFlow() }, speaker, RecordingRouting()),
            VoiceVendors(fakes.speechToText, AnswersInOneSentence, voice, fakes.voiceActivity, fakes.turnEndModel, fakes.consultant, fakes.feedback),
            spokenGreetingClips,
            carTools(),
            noGuestReads,
            NoKnowledge,
            rememberNothing,
            CallLog(VoiceLog { log += it }),
            { TimeZone.UTC },
            testScheduler.timeSource,
        )
        backgroundScope.launch { call.run() }
        return call
    }

    private object AnswersInOneSentence : LanguageModel {
        override suspend fun warmUp() = Unit

        override fun stream(request: ModelRequest): Flow<ModelEvent> = flowOf(ModelEvent.Text("Your car has no codes."))
    }

    private object SendsNoAudio : GeminiStream {
        override suspend fun warmUp(): Int = NO_CONTENT

        override fun startTurn(turn: GeminiTurn) = Unit

        override suspend fun countTurn() = Unit

        override fun events(model: String, body: JsonObject): Flow<JsonObject> = Fixtures.text("tts/no-audio.sse").lines().mapNotNull(SseEvents::event).asFlow()
    }

    private companion object {
        const val NO_CONTENT = 204
        const val SETTLE_MS = 10_000L
        val spokenGreetingClips = ClipPicker({ kind -> if (kind == ClipKind.Pickup) emptyList() else listOf(Clip("${kind.name.lowercase()}_1", kind.name)) }, Random(1))
    }
}
