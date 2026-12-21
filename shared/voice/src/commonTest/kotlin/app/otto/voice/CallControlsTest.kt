package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CallControlsTest {
    private val listening = CallControls(CallState.Listening, AudioMode.Speaker)

    @Test
    fun aHeldSpokenCallSaysOnHoldEvenWhenMuted() {
        val held = listening.copy(hold = HoldCause.Loss, muted = true)
        assertEquals(CallFace.OnHold, held.face)
        assertTrue(held.showsMuted)
    }

    @Test
    fun aLastingLossOrARefusalResumesOnTheSpeakerKeyInTheSameMode() {
        for (cause in listOf(HoldCause.Loss, HoldCause.Refused)) {
            val held = listening.copy(mode = AudioMode.Handset, hold = cause)
            assertTrue(held.resumesOnTap, "$cause")
            assertEquals(AudioMode.Handset, held.speakerTap, "$cause")
        }
    }

    @Test
    fun aShortLossWaitsAndTheSpeakerKeyStillSwitches() {
        val held = listening.copy(hold = HoldCause.LossTransient)
        assertEquals(CallFace.OnHold, held.face)
        assertFalse(held.resumesOnTap)
        assertEquals(AudioMode.Handset, held.speakerTap)
    }

    @Test
    fun aHoldDoesNotShowInChatOnlyOrAfterTheCall() {
        assertNull(listening.copy(mode = AudioMode.ChatOnly, hold = HoldCause.Loss).heldCause)
        assertEquals(CallFace.Listening, listening.copy(mode = AudioMode.ChatOnly, hold = HoldCause.Loss).face)
        assertEquals(CallFace.Ended, listening.copy(call = CallState.Ended, hold = HoldCause.Loss).face)
    }

    @Test
    fun aMutedCallSaysMutedOnlyWhereOttoWouldListen() {
        assertEquals(CallFace.Muted, listening.copy(muted = true).face)
        assertEquals(CallFace.Talking, listening.copy(call = CallState.Speaking, muted = true).face)
        assertEquals(CallFace.Listening, listening.copy(mode = AudioMode.ChatOnly, muted = true).face)
    }

    @Test
    fun theSpeakerKeyTogglesBetweenTheLoudspeakerAndTheEarpiece() {
        assertEquals(AudioMode.Handset, listening.speakerTap)
        assertEquals(AudioMode.Speaker, listening.copy(mode = AudioMode.Handset).speakerTap)
        assertEquals(AudioMode.Speaker, listening.copy(mode = AudioMode.ChatOnly).speakerTap)
    }

    @Test
    fun theChatKeyOpensAndClosesTheChatDuringAVoiceCall() {
        assertEquals(ShowChat(open = true), listening.chatTap)
        assertEquals(ShowChat(open = false), listening.chatting(true).chatTap)
        assertFalse(listening.chatting(true).focus)
    }

    @Test
    fun theChatKeyGoesBackToTheVoiceRouteFromChatOnly() {
        val chat = listening.copy(mode = AudioMode.ChatOnly, voiceMode = AudioMode.Handset)
        assertEquals(SwitchToVoice(AudioMode.Handset), chat.chatTap)
        assertTrue(chat.typing)
    }
}
