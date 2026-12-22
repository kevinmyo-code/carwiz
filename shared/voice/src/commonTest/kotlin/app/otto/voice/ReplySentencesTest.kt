package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ReplySentencesTest {
    private val end = SpeechPiece.SentenceEnd

    private data class Run(val tone: Tone, val pieces: List<SpeechPiece>)

    private fun run(vararg pieces: SpeechPiece, tone: Tone = Tone.Advisor) = Run(tone, pieces.toList())

    private fun words(text: String) = SpeechPiece.Words(text)

    private suspend fun runs(reply: Flow<ReplyText>): List<Run> = coroutineScope {
        ReplySentences(ToneGuard()) { _, _ -> }.of(this, reply).consumeAsFlow().toList().map { Run(it.tone, it.pieces.toList()) }
    }

    @Test
    fun sentencesInOneToneAreOneRunInWholeWordsWithAnEndAfterEach() = runTest {
        val got = runs(replyOf("Your car ", "has one ", "code. It is ", "P0420. Want ", "more?"))
        val expected = run(words("Your car has one "), words("code."), end, words(" It is "), words("P0420."), end, words(" Want "), words("more?"), end)
        assertEquals(listOf(expected), got)
    }

    @Test
    fun theFirstPieceWaitsForFourWordsAndLaterPiecesGoAsTheyCome() = runTest {
        val got = runs(replyOf("Your ", "car ", "has ", "one ", "code ", "stored now."))
        assertEquals(listOf(run(words("Your car has one "), words("code "), words("stored "), words("now."), end)), got)
    }

    @Test
    fun aShortFirstPhraseThatEndsInAMarkGoesAtOnce() = runTest {
        val got = runs(replyOf("Okay, ", "your ", "car ", "has one code."))
        assertEquals(listOf(run(words("Okay, "), words("your "), words("car "), words("has one "), words("code."), end)), got)
    }

    @Test
    fun aPartWordWaitsForTheRestOfTheWord() = runTest {
        val got = runs(replyOf("Your ca", "r has one code."))
        assertEquals(listOf(run(words("Your car has one "), words("code."), end)), got)
    }

    @Test
    fun theWrittenPiecesJoinToTheSentencesTheSplitterWouldCut() = runTest {
        val got = runs(replyOf("  It runs ", "hot, so pull ", "over now.\n\nThen call me."))
        assertEquals(listOf("It runs hot, so pull over now.", " Then call me."), got.single().pieces.sentences())
    }

    @Test
    fun aLightReplyWaitsForEachWholeSentenceAndIsStillOneRun() = runTest {
        val atMs = mutableListOf<Pair<Long, SpeechPiece>>()
        val reply = flow {
            listOf("Good ", "news there. ", "It ", "runs ", "just ", "fine.").forEach {
                delay(100)
                emit(ReplyText(it, Tone.Relaxed))
            }
        }
        coroutineScope {
            val run = ReplySentences(ToneGuard()) { _, _ -> }.of(this, reply).consumeAsFlow().toList().single()
            assertEquals(Tone.Relaxed, run.tone)
        }
        coroutineScope {
            val startedAtMs = testScheduler.currentTime
            val run = ReplySentences(ToneGuard()) { _, _ -> }.of(this, reply).receive()
            run.pieces.collect { atMs += testScheduler.currentTime - startedAtMs to it }
        }
        assertEquals(listOf(200L to words("Good news there."), 200L to end, 600L to words(" It runs just fine."), 600L to end), atMs)
    }

    @Test
    fun aLightFirstSentenceWaitsWholeSoTheToneGuardCanReadIt() = runTest {
        listOf(Tone.Relaxed, Tone.Glad, Tone.Laughing).forEach { tone ->
            val got = runs(replyOf("You should pull ", "over now.", tone = tone))
            assertEquals(listOf(run(words("You should pull over now."), end)), got, tone.name)
        }
    }

    @Test
    fun aLongFirstSentenceWithACommaEndsOnlyAtItsOwnEnd() = runTest {
        val pieces = arrayOf("Your ", "brake light ", "comes on ", "when the ", "fluid is low, ", "so check it.")
        val written = run(words("Your brake light comes on "), words("when the "), words("fluid is low, "), words("so check "), words("it."), end)
        val whole = run(words("Your brake light comes on when the fluid is low, so check it."), end, tone = Tone.Relaxed)
        assertEquals(listOf(written), runs(replyOf(*pieces)))
        assertEquals(listOf(whole), runs(replyOf(*pieces, tone = Tone.Relaxed)))
    }

    @Test
    fun aGuessIsWrittenAsItComes() = runTest {
        val got = runs(replyOf("Uh, probably ", "a heat shield.", tone = Tone.Guessing))
        assertEquals(listOf(run(words("Uh, probably a heat "), words("shield."), end, tone = Tone.Guessing)), got)
    }

    @Test
    fun aReplyThatOpensWithALaughStaysOneRunToItsEnd() = runTest {
        val laughing = runs(replyOf("Fair enough. ", "It can wait. ", "Drive safe.", tone = Tone.Laughing))
        val thenRelaxed = runs(flowOf(ReplyText("Fair enough. ", Tone.Laughing), ReplyText("It can wait. Drive safe.", Tone.Relaxed)))
        val expected = run(words("Fair enough."), end, words(" It can wait."), end, words(" Drive safe."), end, tone = Tone.Laughing)
        assertEquals(listOf(listOf(expected), listOf(expected)), listOf(laughing, thenRelaxed))
    }

    @Test
    fun aLaughingReplyThatStallsLaughsOnce() = runTest {
        val reply = flow {
            emit(ReplyText("Fair ", Tone.Laughing))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("enough. It can ", Tone.Laughing))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("wait. Drive safe.", Tone.Laughing))
        }
        val laugh = run(words("Fair enough."), end, tone = Tone.Laughing)
        assertEquals(listOf(laugh, run(words("It can wait."), end, words(" Drive safe."), end, tone = Tone.Relaxed)), runs(reply))
    }

    @Test
    fun aLaughAfterAnotherToneOpenedTheReplyIsRelaxed() = runTest {
        val got = runs(flowOf(ReplyText("Checking now. ", Tone.Concerned), ReplyText("It can wait.", Tone.Laughing)))
        assertEquals(listOf(Tone.Concerned, Tone.Relaxed), got.map { it.tone })
    }

    @Test
    fun aDropInALaterSentenceStartsANewRunThatTheRestStaysIn() = runTest {
        val got = runs(replyOf("Nice one. ", "But pull over now. ", "Then call me.", tone = Tone.Relaxed))
        val dropped = run(words("But pull over now."), end, words(" Then call me."), end)
        assertEquals(listOf(run(words("Nice one."), end, tone = Tone.Relaxed), dropped), got)
    }

    @Test
    fun anotherToneStartsANewRunWhoseFirstPieceWaitsAgain() = runTest {
        val got = runs(flowOf(ReplyText("Checking now. ", Tone.Concerned), ReplyText("Hang ", Tone.Advisor), ReplyText("on a second ", Tone.Advisor), ReplyText("please.", Tone.Advisor)))
        assertEquals(listOf(run(words("Checking now."), end, tone = Tone.Concerned), run(words("Hang on a second "), words("please."), end)), got)
    }

    @Test
    fun aStallMidSentenceClosesTheRunAndTheRestIsANewOne() = runTest {
        val reply = flow {
            emit(ReplyText("Let me ", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("check. Done.", Tone.Advisor))
        }
        assertEquals(listOf(run(words("Let me "), end), run(words("check."), end, words(" Done."), end)), runs(reply))
    }

    @Test
    fun aStallBetweenSentencesClosesTheRun() = runTest {
        val reply = flow {
            emit(ReplyText("Hang on, let me look. ", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("Your car has one code.", Tone.Advisor))
        }
        assertEquals(listOf(run(words("Hang on, let me look."), end), run(words("Your car has one "), words("code."), end)), runs(reply))
    }

    @Test
    fun aStallAfterAWordWithNoSpaceStillWritesThatWord() = runTest {
        val reply = flow {
            emit(ReplyText("Okay.", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText(" Your car has one code.", Tone.Advisor))
        }
        assertEquals(listOf(run(words("Okay."), end), run(words("Your car has one "), words("code."), end)), runs(reply))
    }

    @Test
    fun aLightSentenceThatIsLongInComingClosesTheRunBeforeIt() = runTest {
        val reply = flow {
            emit(ReplyText("Nice one. ", Tone.Relaxed))
            repeat(6) {
                delay(ReplySentences.WRITING_STALL / 5)
                emit(ReplyText("Again ", Tone.Relaxed))
            }
            emit(ReplyText("fine.", Tone.Relaxed))
        }
        assertEquals(listOf(listOf("Nice one."), listOf("Again Again Again Again Again Again fine.")), runs(reply).map { it.pieces.sentences() })
    }

    @Test
    fun aSentenceEndsWhereItsOwnTextEndsAlsoWhenTheNextIsWritten() = runTest {
        val run = ReplySentences(ToneGuard()) { _, _ -> }.of(this, replyOf("One code. ", "Two of ", "them.")).receive()
        run.pieces.toList()
        assertEquals(listOf("One code.".length, "One code. Two of them.".length), listOf(run.endOf(0), run.endOf(1)))
    }

    @Test
    fun aFailedReplyFailsTheSentences() = runTest {
        val reply = flow {
            emit(ReplyText("Your car ", Tone.Advisor))
            throw VendorTroubleForTest()
        }
        val failure = runCatching { runs(reply) }.exceptionOrNull()
        assertIs<VendorTroubleForTest>(failure)
    }

    private class VendorTroubleForTest : Exception("model failed")
}
