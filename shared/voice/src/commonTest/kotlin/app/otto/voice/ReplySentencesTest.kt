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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ReplySentencesTest {
    private data class Run(val tone: Tone, val sentences: List<String>)

    private fun run(vararg sentences: String, tone: Tone = Tone.Advisor) = Run(tone, sentences.toList())

    private suspend fun runs(reply: Flow<ReplyText>, opener: DoubledOpener? = null): List<Run> = coroutineScope {
        ReplySentences(ToneGuard(), { opener?.cutFrom(it) ?: it }) { _, _ -> }.of(this, reply).consumeAsFlow().toList().map { Run(it.tone, it.sentences.toList()) }
    }

    @Test
    fun sentencesInOneToneAreOneRunOfWholeSentences() = runTest {
        val got = runs(replyOf("Your car ", "has one ", "code. It is ", "P0420. Want ", "more?"))
        assertEquals(listOf(run("Your car has one code.", "It is P0420.", "Want more?")), got)
    }

    @Test
    fun inEveryToneTheVoiceGetsEachSentenceOnceAndWholeWhenItsLastWordIsWritten() = runTest {
        val words = listOf("Your ", "brake light ", "comes on ", "when the ", "fluid is low, ", "so check it. ", "Then ", "call me ", "back. ", "Drive ", "safe")
        Tone.entries.forEach { tone ->
            val startedAtMs = testScheduler.currentTime
            val reply = flow {
                words.forEach {
                    delay(50)
                    emit(ReplyText(it, tone))
                }
            }
            val handed = coroutineScope {
                ReplySentences(ToneGuard()) { _, _ -> }.of(this, reply).consumeAsFlow().map { run ->
                    run.sentences.map { testScheduler.currentTime - startedAtMs to it }.toList()
                }.toList()
            }
            val sentences = listOf(300L to "Your brake light comes on when the fluid is low, so check it.", 450L to "Then call me back.", 550L to "Drive safe")
            assertEquals(listOf(sentences), handed, tone.name)
        }
    }

    @Test
    fun aPartWordWaitsForTheRestOfTheWord() = runTest {
        val got = runs(replyOf("Your ca", "r has one code."))
        assertEquals(listOf(run("Your car has one code.")), got)
    }

    @Test
    fun theSentencesAreTheOnesTheSplitterCuts() = runTest {
        val got = runs(replyOf("  It runs ", "hot, so pull ", "over now.\n\nThen call me."))
        assertEquals(listOf(run("It runs hot, so pull over now.", "Then call me.")), got)
    }

    @Test
    fun aLightFirstSentenceWaitsWholeSoTheToneGuardCanReadIt() = runTest {
        listOf(Tone.Relaxed, Tone.Glad, Tone.Laughing).forEach { tone ->
            val got = runs(replyOf("You should pull ", "over now.", tone = tone))
            assertEquals(listOf(run("You should pull over now.")), got, tone.name)
        }
    }

    @Test
    fun aReplyThatOpensWithALaughStaysOneRunToItsEnd() = runTest {
        val laughing = runs(replyOf("Fair enough. ", "It can wait. ", "Drive safe.", tone = Tone.Laughing))
        val thenRelaxed = runs(flowOf(ReplyText("Fair enough. ", Tone.Laughing), ReplyText("It can wait. Drive safe.", Tone.Relaxed)))
        val expected = run("Fair enough.", "It can wait.", "Drive safe.", tone = Tone.Laughing)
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
        val laugh = run("Fair enough.", tone = Tone.Laughing)
        assertEquals(listOf(laugh, run("It can wait.", "Drive safe.", tone = Tone.Relaxed)), runs(reply))
    }

    @Test
    fun aLaughAfterAnotherToneOpenedTheReplyIsRelaxed() = runTest {
        val got = runs(flowOf(ReplyText("Checking now. ", Tone.Concerned), ReplyText("It can wait.", Tone.Laughing)))
        assertEquals(listOf(Tone.Concerned, Tone.Relaxed), got.map { it.tone })
    }

    @Test
    fun aDropInALaterSentenceStartsANewRunThatTheRestStaysIn() = runTest {
        val got = runs(replyOf("Nice one. ", "But pull over now. ", "Then call me.", tone = Tone.Relaxed))
        assertEquals(listOf(run("Nice one.", tone = Tone.Relaxed), run("But pull over now.", "Then call me.")), got)
    }

    @Test
    fun anotherToneStartsANewRun() = runTest {
        val got = runs(flowOf(ReplyText("Checking now. ", Tone.Concerned), ReplyText("Hang ", Tone.Advisor), ReplyText("on a second ", Tone.Advisor), ReplyText("please.", Tone.Advisor)))
        assertEquals(listOf(run("Checking now.", tone = Tone.Concerned), run("Hang on a second please.")), got)
    }

    @Test
    fun aPauseInTheFirstSentenceGivesItWhole() = runTest {
        val reply = flow {
            emit(ReplyText("Let me ", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("check. Done.", Tone.Advisor))
        }
        assertEquals(listOf(run("Let me check.", "Done.")), runs(reply))
    }

    @Test
    fun aPauseInTheMiddleOfALaterSentenceGivesItWholeInANewRun() = runTest {
        val reply = flow {
            emit(ReplyText("Hang on. Let me ", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("check. Done.", Tone.Advisor))
        }
        assertEquals(listOf(run("Hang on."), run("Let me check.", "Done.")), runs(reply))
    }

    @Test
    fun aStallBetweenSentencesClosesTheRun() = runTest {
        val reply = flow {
            emit(ReplyText("Hang on, let me look. ", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("Your car has one code.", Tone.Advisor))
        }
        assertEquals(listOf(run("Hang on, let me look."), run("Your car has one code.")), runs(reply))
    }

    @Test
    fun aPauseAfterADecimalPointDoesNotCutTheNumber() = runTest {
        val reply = flow {
            emit(ReplyText("It reads 14.", Tone.Advisor))
            delay(ReplySentences.WRITING_STALL * 2)
            emit(ReplyText("2 volts.", Tone.Advisor))
        }
        assertEquals(listOf(run("It reads 14.2 volts.")), runs(reply))
    }

    @Test
    fun aSentenceThatIsLongInComingClosesTheRunBeforeIt() = runTest {
        listOf(Tone.Advisor, Tone.Relaxed).forEach { tone ->
            val reply = flow {
                emit(ReplyText("Nice one. ", tone))
                repeat(6) {
                    delay(ReplySentences.WRITING_STALL / 5)
                    emit(ReplyText("Again ", tone))
                }
                emit(ReplyText("fine.", tone))
            }
            assertEquals(listOf(run("Nice one.", tone = tone), run("Again Again Again Again Again Again fine.", tone = tone)), runs(reply))
        }
    }

    @Test
    fun aSentenceEndsWhereItsOwnTextEndsAlsoWhenTheNextIsWritten() = runTest {
        val run = ReplySentences(ToneGuard()) { _, _ -> }.of(this, replyOf("One code. ", "Two of ", "them.")).receive()
        run.sentences.toList()
        assertEquals(listOf("One code.".length, "One code. Two of them.".length), listOf(run.endOf(0), run.endOf(1)))
    }

    private val afterOkay = DoubledOpener(QuickSound(ClipKind.NotedAck, Clip("okay", "Okay.")))

    @Test
    fun afterAQuickSoundTheAnswerLosesItsOpenerOnlyAtItsStart() = runTest {
        val reply = replyOf("Okay, the big ", "thing is P0420. ", "Okay, that is it.")
        assertEquals(listOf(run("the big thing is P0420.", "Okay, that is it.")), runs(reply, afterOkay))
        assertEquals(listOf(run("Okay, the big thing is P0420.", "Okay, that is it.")), runs(reply))
    }

    @Test
    fun anOpenerThatIsAWholeSentenceIsLeftOutWhenMoreFollows() = runTest {
        assertEquals(listOf(run("Your battery is low.")), runs(replyOf("Got it. ", "Okay. ", "Your battery is low."), afterOkay))
    }

    @Test
    fun anOpenerThatIsTheWholeAnswerIsSaid() = runTest {
        assertEquals(listOf(run("Got it.")), runs(replyOf("Got it."), afterOkay))
        assertEquals(listOf(run("Got it.")), runs(replyOf("Got ", "it.\n"), afterOkay))
    }

    @Test
    fun theFirstSpokenSentenceKeepsItsToneWhenAnOpenerIsLeftOut() = runTest {
        val got = runs(replyOf("Okay. ", "Fair enough. ", "Drive safe.", tone = Tone.Laughing), afterOkay)
        assertEquals(listOf(run("Fair enough.", "Drive safe.", tone = Tone.Laughing)), got)
    }

    @Test
    fun aSentenceEndsWhereItEndsInTheFullTextThoughItsOpenerIsLeftOut() = runTest {
        val run = ReplySentences(ToneGuard(), afterOkay::cutFrom) { _, _ -> }.of(this, replyOf("Got it. ", "Okay, one code. ", "Two.")).receive()
        assertEquals(listOf("one code.", "Two."), run.sentences.toList())
        assertEquals(listOf("Got it. Okay, one code.".length, "Got it. Okay, one code. Two.".length), listOf(run.endOf(0), run.endOf(1)))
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
