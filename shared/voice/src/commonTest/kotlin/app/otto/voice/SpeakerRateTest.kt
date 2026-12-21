package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith

class SpeakerRateTest {
    private val rate = ReplyAudio.SAMPLE_RATE_HZ

    @Test
    fun aClipAtTheSpeakersRatePlaysAsDecoded() {
        assertContentEquals(shortArrayOf(1, -2, 3), SpeakerRate.of(DecodedClip(shortArrayOf(1, -2, 3), rate), "a.m4a"))
    }

    @Test
    fun aDecoderThatDoublesTheRateIsBroughtBackByAveragingEachPair() {
        assertContentEquals(shortArrayOf(2, -5), SpeakerRate.of(DecodedClip(shortArrayOf(1, 3, -4, -6, 9), rate * 2), "a.m4a"))
    }

    @Test
    fun aRateTheSpeakerCannotDivideFailsLoudly() {
        assertFailsWith<IllegalStateException> { SpeakerRate.of(DecodedClip(shortArrayOf(1), 44_100), "a.m4a") }
    }
}
