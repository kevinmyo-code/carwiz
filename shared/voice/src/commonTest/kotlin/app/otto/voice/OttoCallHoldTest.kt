package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class OttoCallHoldTest {
    @Test
    fun aPhoneCallHoldsOttoUntilItEndsAndTheScreenSeesTheHold() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(1)
        assertEquals(HoldCause.LossTransient, parts.call.onHold.value)
        assertFalse(parts.speaker.playing)
        parts.holds.value = CallHold.Released
        delay(1)
        assertNull(parts.call.onHold.value)
        parts.holds.value = CallHold.Held(HoldCause.Loss)
        delay(1)
        calling.cancel()
        calling.join()
        assertEquals(
            listOf("hold_start reason=loss_transient", "hold_end reason=gain", "hold_start reason=loss", "hold_end reason=call_end"),
            parts.log.filter { it.startsWith("hold_") },
        )
    }

    @Test
    fun aTypedQuestionWhileHeldGetsATextAnswerAndNothingIsSpoken() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(100)
        val spokenBefore = parts.textToSpeech.spoken.toList()
        parts.call.type("Any codes?")
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals("You have one code, P0420.", parts.call.transcript.value.last().text)
        assertEquals(spokenBefore, parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played.filter { it.atMs >= 100 })
    }

    @Test
    fun aPhotoSentWhileHeldGetsATextAnswerAndNothingIsSpoken() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(100)
        val spokenBefore = parts.textToSpeech.spoken.toList()
        parts.call.show(aCoolantLeak)
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals("You have one code, P0420.", parts.call.transcript.value.last().text)
        assertEquals(spokenBefore, parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played.filter { it.atMs >= 100 })
    }

    @Test
    fun aLastingLossAfterATransientOneNeverCutsAnAnswerGivenDuringTheHold() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(100)
        parts.call.type("Any codes?")
        delay(1)
        parts.holds.value = CallHold.Held(HoldCause.Loss)
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals("You have one code, P0420.", parts.call.transcript.value.last().text)
        assertEquals(HoldCause.Loss, parts.call.onHold.value)
    }

    @Test
    fun aCallStartedHeldNeverRingsAndSaysNothingUntilReleased() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, holds = MutableStateFlow(CallHold.Held(HoldCause.Refused)))
        val calling = launch { parts.call.run() }
        delay(2_000)
        assertEquals(emptyList(), parts.speaker.played)
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        calling.cancel()
        calling.join()
        assertEquals(listOf("hold_start reason=refused", "hold_end reason=call_end"), parts.log.filter { it.startsWith("hold_") })
    }

    @Test
    fun aHoldDuringTheGreetingStopsItAndOttoStaysQuiet() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(1)))
        val calling = launch { parts.call.run() }
        delay(260)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(3_000)
        calling.cancel()
        calling.join()
        assertEquals(emptyList(), parts.speaker.played.filter { it.atMs >= 260 })
        assertEquals(CallState.Ended, parts.call.state.value)
        assertTrue(parts.call.transcript.value.size <= 1, "transcript ${parts.call.transcript.value}")
    }

    @Test
    fun aCallStartedHeldSaysItsPickupWhenTheHoldEnds() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, holds = MutableStateFlow(CallHold.Held(HoldCause.LossTransient)))
        val calling = launch { parts.call.run() }
        delay(2_000)
        parts.holds.value = CallHold.Released
        delay(3_000)
        calling.cancel()
        calling.join()
        assertTrue(parts.speaker.played.any { it.what.startsWith("pickup_") && it.atMs >= 2_000 }, "played ${parts.speaker.played}")
        assertEquals(1, parts.call.transcript.value.count { it.text.startsWith("Otto says pickup") }, "transcript ${parts.call.transcript.value}")
        assertTrue(parts.call.transcript.value.all { it.at.inWholeMilliseconds >= 2_000 }, "transcript ${parts.call.transcript.value}")
    }

    @Test
    fun aCallStartedHeldHasOneOpeningLineInTheHistoryAfterTheHold() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, holds = MutableStateFlow(CallHold.Held(HoldCause.LossTransient)))
        val calling = launch { parts.call.run() }
        delay(2_000)
        parts.holds.value = CallHold.Released
        delay(5_000)
        parts.call.type("Any codes?")
        delay(3_000)
        calling.cancel()
        calling.join()
        val conversation = parts.model.asked.last().conversation
        assertEquals(1, conversation.takeWhile { it !is ModelMessage.UserSaid }.size, "history $conversation")
    }

    @Test
    fun anAnswerTypedWhileTheCallStartedHeldTakesThePlaceOfThePickup() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, holds = MutableStateFlow(CallHold.Held(HoldCause.LossTransient)))
        val calling = launch { parts.call.run() }
        delay(2_000)
        parts.call.type("Any codes?")
        delay(2_000)
        parts.holds.value = CallHold.Released
        delay(3_000)
        calling.cancel()
        calling.join()
        assertEquals(emptyList(), parts.speaker.played.filter { it.what.startsWith("pickup_") })
    }
}
