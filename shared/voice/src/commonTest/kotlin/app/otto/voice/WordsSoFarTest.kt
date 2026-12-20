package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class WordsSoFarTest {
    @Test
    fun wordsHeardAfterTheLastSpeechThatEndClosedReadFinished() {
        assertEquals(WordsRead.Finished, fresh("any codes on my car").read())
    }

    @Test
    fun aGuessOlderThanTheLastSpeechHasNotCaughtUp() {
        val words = WordsSoFar()
        words.heard("check the oil and")
        words.speechHeard()
        assertEquals(WordsRead.Unknown, words.read())
    }

    @Test
    fun wordsEndingOnAnOpenWordReadOpen() {
        listOf("check the oil and", "what about the", "it runs rough when, um").forEach { said ->
            assertEquals(WordsRead.Open, fresh(said).read(), said)
        }
    }

    @Test
    fun wordsStoppingInsideANumberOrACodeReadOpen() {
        listOf("the mileage is one hundred", "it has 112,000", "the code is P", "the code is P04.", "the VIN starts 1 F T E W").forEach { said ->
            assertEquals(WordsRead.Open, fresh(said).read(), said)
        }
    }

    @Test
    fun aWholeTroubleCodeReadsFinished() {
        listOf("the code is P0420", "I have a P0171.", "is U0100 bad").forEach { said ->
            assertEquals(WordsRead.Finished, fresh(said).read(), said)
        }
    }

    @Test
    fun aGuessWithNoWordsReadsUnknown() {
        listOf("", " ...").forEach { said -> assertEquals(WordsRead.Unknown, fresh(said).read(), said) }
    }

    @Test
    fun commandsEndingOnOnOrItReadFinished() {
        listOf("turn it on", "what's that?", "clear it.", "isn\u2019t").forEach { said ->
            assertEquals(WordsRead.Finished, fresh(said).read(), said)
        }
    }

    private fun fresh(said: String) = WordsSoFar().apply {
        speechHeard()
        heard(said)
    }
}
