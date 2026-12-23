package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class StaleTurnOverReplyTest {
    private val answer = listOf("Answer one.", "Answer two.", "Answer three.")

    private fun TestScope.parts(replies: List<List<String>>, heard: List<String>, microphone: Microphone) =
        OttoCallParts(this, AudioMode.Speaker, rounds = replies.map { reply -> reply.map { ModelEvent.Text("$it ") } }, heard = heard, microphone = microphone)

    private fun sentences(count: Int) = (1..count).map { "Sentence number $it is here." }

    private val cutsInBeforeThePhoneRings = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_500), speech(4_000), quiet(20_000))

    private suspend fun OttoCallParts.takeAPhoneCall() {
        holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(5_000)
        holds.value = CallHold.Released
    }

    @Test
    fun aQuestionCutShortByAPhoneCallIsTheOnlyOneAnsweredAfterIt() = runTest {
        val parts = parts(listOf(sentences(20), answer), listOf("Any codes on my car?", "What about the brakes?"), cutsInBeforeThePhoneRings)
        val calling = launch { parts.call.run() }
        delay(9_300)
        parts.takeAPhoneCall()
        delay(3_500)
        calling.cancel()
        calling.join()
        assertEquals(answer, parts.textToSpeech.spoken.dropWhile { it != answer.first() })
        assertTrue(parts.speaker.stoppedAtMs.any { it > 14_300 }, "the old answer plays on before the new one")
    }

    @Test
    fun aNoiseCutShortByAPhoneCallLeavesTheHeldAnswerStoppable() = runTest {
        val parts = parts(listOf(sentences(60), listOf("I'm quiet.")), listOf("Any codes on my car?", "", "Stop talking."), cutsInBeforeThePhoneRings)
        val calling = launch { parts.call.run() }
        delay(9_300)
        parts.takeAPhoneCall()
        delay(7_500)
        calling.cancel()
        calling.join()
        assertEquals("I'm quiet.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun aNoiseThatOutlastsATypedQuestionLeavesItsAnswerStoppable() = runTest {
        val parts = parts(
            listOf(sentences(60), listOf("I'm quiet.")),
            listOf("", "Stop talking."),
            ScriptedVoice(quiet(4_000), speech(2_000), quiet(5_000), speech(1_024), quiet(20_000)),
        )
        val calling = launch { parts.call.run() }
        delay(5_000)
        parts.call.type("Any codes on my car?")
        delay(11_000)
        calling.cancel()
        calling.join()
        assertEquals("I'm quiet.", parts.textToSpeech.spoken.last())
    }
}
