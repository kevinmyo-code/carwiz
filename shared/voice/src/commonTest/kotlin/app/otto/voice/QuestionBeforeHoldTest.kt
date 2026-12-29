package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class QuestionBeforeHoldTest {
    private val asked = ModelMessage.UserSaid("Any codes on my car?")
    private val answer = "You have one code, P0420."

    private fun TestScope.parts() = OttoCallParts(this, AudioMode.Speaker, microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(30_000)))

    private suspend fun TestScope.onceTheQuestionEnded(parts: OttoCallParts, act: suspend () -> Unit) {
        val calling = launch { parts.call.run() }
        while (parts.log.none { it.startsWith("end_of_turn") }) delay(10)
        delay(100)
        assertEquals(emptyList(), parts.model.asked)
        act()
        delay(5_000)
        calling.cancel()
        calling.join()
    }

    @Test
    fun aQuestionFinishedJustBeforeAPhoneCallIsAnsweredWhenItEnds() = runTest {
        val parts = parts()
        var spokenOnHold = 0
        onceTheQuestionEnded(parts) {
            val before = parts.textToSpeech.spoken.size
            parts.holds.value = CallHold.Held(HoldCause.LossTransient)
            delay(3_000)
            spokenOnHold = parts.textToSpeech.spoken.size - before
            parts.holds.value = CallHold.Released
        }
        assertEquals(asked, parts.model.asked.single().conversation.last { it is ModelMessage.UserSaid })
        assertEquals(0, spokenOnHold)
        assertEquals(answer, parts.textToSpeech.spoken.last())
        assertEquals(1, parts.call.transcript.value.count { it.text == answer })
    }

    @Test
    fun aQuestionFinishedJustBeforeATypedMessageStaysInTheHistory() = runTest {
        val parts = parts()
        onceTheQuestionEnded(parts) { parts.call.type("And is it bad?") }
        val said = parts.model.asked.last().conversation.filterIsInstance<ModelMessage.UserSaid>()
        assertEquals(listOf(asked, ModelMessage.UserSaid("And is it bad?")), said)
        val lines = parts.call.transcript.value.filter { it.who == TranscriptLine.Who.User }.map { it.text }
        assertEquals(listOf(asked.text, "And is it bad?"), lines)
    }

    @Test
    fun aQuestionThatStoppedOttoJustBeforeAPhoneCallIsAnsweredWhenItEnds() = runTest {
        val call = CoordinatedCall(
            this,
            ScriptedTurns(
                1_000L to TurnEvent.UserStarted(),
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                4_000L to TurnEvent.UserStarted(via = TurnStartVia.Gate),
                4_256L to TurnEvent.BargeIn,
                5_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                60_000L to TurnEvent.MicCut,
            ),
            reply = listOf("You have one code. ", "It is an old one, and it can wait for a while."),
            heard = listOf("Any codes?", "What does it mean?"),
            sentenceAudio = 4.seconds,
            replyAudioPlays = true,
        )
        launch {
            delay(5_050)
            call.coordinator.hold()
            delay(5_000)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf("Any codes?", "What does it mean?"), call.answerer.asked)
        assertTrue(call.answerer.turnsAtMs.last() < 10_000, "asked at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun aMessageTypedWhileTheVoiceNeverWarmsUpIsStillTaken() = runTest {
        val call = CoordinatedCall(
            this,
            ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early), 60_000L to TurnEvent.MicCut),
            speechToTextWarmUpRefusal = VendorFailure(VendorWait.WarmUp, IllegalStateException("no network")),
        )
        launch {
            delay(20_000)
            call.coordinator.type("Hello?")
        }
        call.coordinator.call()
        assertTrue(call.coordinator.transcript.value.any { it.text == "Hello?" }, "lines ${call.coordinator.transcript.value}")
    }
}
