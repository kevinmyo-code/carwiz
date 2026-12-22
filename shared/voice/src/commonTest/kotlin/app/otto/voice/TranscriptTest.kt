package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration

class TranscriptTest {
    private val transcript = Transcript { Duration.ZERO }.apply {
        ottoSaid("Stop the engine first.")
        ottoSaid("The light is on, and your battery is fine.")
    }

    @Test
    fun wordsMostlyFromOttosLastLineAreHisEvenWithOneHeardWrong() =
        listOf("fine", "Your battery is fine.", "tree is fine").forEach { assertTrue(transcript.ottoJustSaid(it), it) }

    @Test
    fun wordsHalfNewOrOnlyFromAnEarlierLineAreTheUsers() =
        listOf("Stop.", "Hold on.", "What's fine?", "Is it the brakes?").forEach { assertFalse(transcript.ottoJustSaid(it), it) }

    @Test
    fun beforeOttoHasSaidAnythingEveryWordIsTheUsers() = assertFalse(Transcript { Duration.ZERO }.ottoJustSaid("Hello?"))
}
