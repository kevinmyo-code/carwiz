package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WordsSoFarTest {
    @Test
    fun wordsHeardAfterTheLastSpeechThatEndClosedLookFinished() {
        val words = WordsSoFar()
        words.speechHeard()
        words.heard("any codes on my car")
        assertTrue(words.lookFinished())
    }

    @Test
    fun aGuessOlderThanTheLastSpeechHasNotCaughtUp() {
        val words = WordsSoFar()
        words.heard("any codes on my car")
        words.speechHeard()
        assertFalse(words.lookFinished())
    }

    @Test
    fun wordsEndingOnAnOpenWordLookUnfinished() {
        listOf("check the oil and", "what about the", "it runs rough when, um", "").forEach { said ->
            val words = WordsSoFar()
            words.speechHeard()
            words.heard(said)
            assertFalse(words.lookFinished(), said)
        }
    }

    @Test
    fun commandsEndingOnOnOrItLookFinished() {
        listOf("turn it on", "what's that?", "clear it.", "isn\u2019t").forEach { said ->
            val words = WordsSoFar()
            words.speechHeard()
            words.heard(said)
            assertTrue(words.lookFinished(), said)
        }
    }
}
