package app.otto.voice.demo

import app.otto.voice.ClipKind
import app.otto.voice.ReplyAudio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaceholderClipsTest {
    @Test
    fun everyKindButTheGreetingsTheRingAndTheResetTimeHasAPlaceholderWithWordsAndAShortChime() {
        for (kind in ClipKind.entries - ClipKind.Pickup - ClipKind.Intro - ClipKind.Ring - ClipKind.ResetTime) {
            val variants = PlaceholderClips.variants(kind)
            assertTrue(variants.isNotEmpty(), "no $kind placeholder")
            for (clip in variants) {
                val sound = PlaceholderClips.pcm(clip)
                assertTrue(clip.words.isNotBlank())
                assertTrue(sound.size in 1..ReplyAudio.SAMPLE_RATE_HZ, "$clip lasts ${sound.size} samples")
            }
        }
    }

    @Test
    fun theGreetingsHaveNoPlaceholderSoOttoSpeaksThem() {
        assertEquals(emptyList(), PlaceholderClips.variants(ClipKind.Pickup))
        assertEquals(emptyList(), PlaceholderClips.variants(ClipKind.Intro))
    }

    @Test
    fun theRingHasNoPlaceholderSoTheCallRingsWithItsOwnTone() {
        assertEquals(emptyList(), PlaceholderClips.variants(ClipKind.Ring))
    }

    @Test
    fun theResetTimeHasNoPlaceholderSoAnUnrenderedHourIsLeftUnsaid() {
        assertEquals(emptyList(), PlaceholderClips.variants(ClipKind.ResetTime))
    }
}
