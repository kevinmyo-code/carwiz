package app.otto.voice.demo

import app.otto.voice.ClipKind
import app.otto.voice.ReplyAudio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaceholderClipsTest {
    @Test
    fun everyKindHasAPlaceholderWithWordsAndAShortChime() {
        for (kind in ClipKind.entries) {
            val variants = PlaceholderClips.variants(kind)
            assertTrue(variants.isNotEmpty(), "no $kind placeholder")
            for (clip in variants) {
                val sound = PlaceholderClips.pcm(clip)
                assertTrue(clip.words.isNotBlank())
                assertTrue(sound.size in 1..ReplyAudio.SAMPLE_RATE_HZ, "$clip lasts ${sound.size} samples")
            }
        }
        assertEquals("Otto here!", PlaceholderClips.variants(ClipKind.Pickup).first().words)
    }
}
