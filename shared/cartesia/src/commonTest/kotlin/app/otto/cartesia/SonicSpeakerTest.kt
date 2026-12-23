package app.otto.cartesia

import app.otto.voice.OttoVoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SonicSpeakerTest {
    @Test
    fun theStandardVoiceIsAlwaysReadyAndSpeaksAtTheTablesSpeeds() {
        assertTrue(OttoVoice.Standard in SonicSpeaker.ready)
        val wade = checkNotNull(SonicSpeaker.of(OttoVoice.Standard))
        assertEquals(SonicVoice.VOICE, wade.voiceId)
        for (voice in SonicVoice.entries) assertEquals(voice.speed, wade.speed(voice), "$voice")
    }

    @Test
    fun anEmptySlotHoldsNoVoiceAndAFilledOneDoes() {
        assertNull(SonicSpeaker.inSlot("", 1.0))
        assertEquals("some-id", SonicSpeaker.inSlot("some-id", 1.0)?.voiceId)
    }
}
