package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ReplySentencesTest {
    private sealed interface Got {
        val tone: Tone

        data class Whole(val text: String, override val tone: Tone) : Got

        data class Written(val pieces: List<String>, override val tone: Tone) : Got
    }

    private suspend fun sentences(reply: Flow<ReplyText>, writeFirst: Boolean = true): List<Got> = coroutineScope {
        ReplySentences(ToneGuard(), { _, _ -> }, writeFirst).of(this, reply).consumeAsFlow().toList().map {
            when (it) {
                is ReplySentence.Whole -> Got.Whole(it.text, it.tone)
                is ReplySentence.Written -> Got.Written(it.pieces.consumeAsFlow().toList(), it.tone)
            }
        }
    }

    @Test
    fun theFirstSentenceIsWrittenInWholeWordsAndTheRestComeWhole() = runTest {
        val got = sentences(replyOf("Your car ", "has one ", "code. It is ", "P0420."))
        assertEquals(listOf(Got.Written(listOf("Your car has one ", "code."), Tone.Advisor), Got.Whole("It is P0420.", Tone.Advisor)), got)
    }

    @Test
    fun theFirstPieceWaitsForFourWordsAndLaterPiecesGoAsTheyCome() = runTest {
        val got = sentences(replyOf("Your ", "car ", "has ", "one ", "code ", "stored now."))
        assertEquals(listOf(Got.Written(listOf("Your car has one ", "code ", "stored ", "now."), Tone.Advisor)), got)
    }

    @Test
    fun aShortFirstPhraseThatEndsInAMarkGoesAtOnce() = runTest {
        val got = sentences(replyOf("Okay, ", "your ", "car ", "has one code."))
        assertEquals(listOf(Got.Written(listOf("Okay, ", "your ", "car ", "has one ", "code."), Tone.Advisor)), got)
    }

    @Test
    fun aPartWordWaitsForTheRestOfTheWord() = runTest {
        val got = sentences(replyOf("Your ca", "r has one code."))
        assertEquals(listOf(Got.Written(listOf("Your car has one ", "code."), Tone.Advisor)), got)
    }

    @Test
    fun theWrittenPiecesJoinToTheSentenceTheSplitterWouldCut() = runTest {
        val written = sentences(replyOf("  It runs ", "hot, so pull ", "over now. Then call me."))
        val whole = sentences(replyOf("  It runs ", "hot, so pull ", "over now. Then call me."), writeFirst = false)
        assertEquals((whole.first() as Got.Whole).text, (written.first() as Got.Written).pieces.joinToString(""))
        assertEquals(whole.drop(1), written.drop(1))
    }

    @Test
    fun aLightFirstSentenceWaitsWholeSoTheToneGuardCanReadIt() = runTest {
        listOf(Tone.Relaxed, Tone.Glad, Tone.Laughing).forEach { tone ->
            val got = sentences(replyOf("You should pull ", "over now.", tone = tone))
            assertEquals(listOf(Got.Whole("You should pull over now.", Tone.Advisor)), got, tone.name)
        }
    }

    @Test
    fun aGuessIsWrittenAsItComes() = runTest {
        val got = sentences(replyOf("Uh, probably ", "a heat shield.", tone = Tone.Guessing))
        assertEquals(listOf(Got.Written(listOf("Uh, probably a heat ", "shield."), Tone.Guessing)), got)
    }

    @Test
    fun aLaughingReplyLaughsOnlyInItsFirstSentence() = runTest {
        listOf(true, false).forEach { writeFirst ->
            val got = sentences(replyOf("Fair enough. ", "It can wait. ", "Drive safe.", tone = Tone.Laughing), writeFirst)
            assertEquals(listOf(Tone.Laughing, Tone.Relaxed, Tone.Relaxed), got.map { it.tone }, "writeFirst $writeFirst")
        }
    }

    @Test
    fun aLaughingReplyThatStallsMidSentenceLaughsOnce() = runTest {
        val reply = flow {
            emit(ReplyText("Fair ", Tone.Laughing))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("enough. It can wait.", Tone.Laughing))
        }
        val tones = sentences(reply).map { it.tone }
        assertEquals(Tone.Laughing, tones.first())
        assertEquals(setOf(Tone.Relaxed), tones.drop(1).toSet())
    }

    @Test
    fun aStallMidSentenceClosesTheWrittenPartAndTheRestIsSpokenWhole() = runTest {
        val reply = flow {
            emit(ReplyText("Let me ", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("check. Done.", Tone.Advisor))
        }
        val got = sentences(reply)
        assertEquals(listOf(Got.Written(listOf("Let me "), Tone.Advisor), Got.Whole("check.", Tone.Advisor), Got.Whole("Done.", Tone.Advisor)), got)
    }

    @Test
    fun aStallAfterAWordWithNoSpaceStillWritesThatWord() = runTest {
        val reply = flow {
            emit(ReplyText("Okay.", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText(" Your car has one code.", Tone.Advisor))
        }
        val got = sentences(reply)
        assertEquals(listOf(Got.Written(listOf("Okay."), Tone.Advisor), Got.Whole("Your car has one code.", Tone.Advisor)), got)
    }

    @Test
    fun theWrittenSentenceEndsWhereItsTextEnds() = runTest {
        val written = ReplySentences(ToneGuard(), { _, _ -> }, writeFirst = true).of(this, replyOf("One code. ", "Two.")).receive()
        assertIs<ReplySentence.Written>(written).pieces.consumeAsFlow().toList()
        assertEquals("One code.".length, written.end)
    }

    @Test
    fun aFailedReplyFailsTheSentences() = runTest {
        val reply = flow {
            emit(ReplyText("Your car ", Tone.Advisor))
            throw VendorTroubleForTest()
        }
        val failure = runCatching { sentences(reply) }.exceptionOrNull()
        assertIs<VendorTroubleForTest>(failure)
    }

    private class VendorTroubleForTest : Exception("model failed")
}
