package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ConsultTalkTest {
    private val consultant = FakeConsultant()
    private val consult = ModelEvent.ToolCall("consult", mapOf("question" to "Why?"))
    private val readings = mapOf("read_freeze_frame" to "frame", "read_monitor_tests" to "tests", "summarize_live_data" to "live")
    private val askedDeeper = "Take a deeper look."

    private fun owner(said: String) = TalkLine(TalkLine.Who.Owner, said)

    private fun otto(said: String) = TalkLine(TalkLine.Who.Otto, said)

    private fun TestScope.answerer(vararg rounds: List<ModelEvent>) = ModelAndTools(
        FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList()),
        FakeCarTools(readings, snapshot = civicWithTwoCodes, adapter = obdLinkConnected),
        KnownIssues(FakeVehicleKnowledge()),
        FakeMemory(),
        TurnTimer(testScheduler.timeSource, RecordedMarks()),
        consultant,
        {},
        SaveConfirmations(Random(1)),
        unusedFeedback,
        { TimeZone.UTC },
    )

    private fun says(words: String) = listOf(ModelEvent.Text(words))

    private suspend fun ModelAndTools.consultTalk(said: String = askedDeeper): List<TalkLine> {
        answer(ModelMessage.UserSaid(said)).words()
        return consultant.asked.single().talk
    }

    @Test
    fun theConsultHearsWhatBothSaidAndNoToolResultOrPhoto() = runTest {
        val answerer = answerer(listOf(ModelEvent.ToolCall("read_freeze_frame", emptyMap())), says("It misfired at idle."), says("That is a coil."), listOf(consult), says("Done."))
        answerer.said("Otto here.")
        answerer.answer(ModelMessage.UserSaid("It shakes at idle.")).words()
        answerer.answer(ModelMessage.UserShowed(Photo(byteArrayOf(1), PhotoType.Jpeg))).words()
        assertEquals(
            listOf(otto("Otto here."), owner("It shakes at idle."), otto("It misfired at idle."), otto("That is a coil."), owner(askedDeeper)),
            answerer.consultTalk(),
        )
    }

    @Test
    fun aReplyTheUserCutOffIsSentOnlyAsFarAsItWasHeard() = runTest {
        val answerer = answerer(says("Check the coil. Then swap the plugs."), listOf(consult), says("Done."))
        val shakes = ModelMessage.UserSaid("It shakes.")
        answerer.answer(shakes).words()
        answerer.heard(shakes, "Check the coil.".length)
        assertEquals(listOf(owner("It shakes."), otto("Check the coil."), owner(askedDeeper)), answerer.consultTalk())
    }

    @Test
    fun aVinSpokenOrTypedIsLeftOutAndTheRestOfTheLineStays() = runTest {
        val answerer = answerer(says("Got it."), says("Got it."), listOf(consult), says("Done."))
        answerer.answer(ModelMessage.UserSaid("The VIN is 1HGCM82633A004352, and it shakes.")).words()
        answerer.answer(ModelMessage.UserSaid("Again, 1HGCM  82633\nA004352.")).words()
        assertEquals(listOf("The VIN is , and it shakes.", "Got it.", "Again, .", "Got it.", askedDeeper), answerer.consultTalk().map { it.said })
    }

    @Test
    fun aLongPasteIsSentWholeInPiecesTheServerTakes() = runTest {
        val pasted = List(1_200) { "word$it" }.joinToString(" ")
        val talk = answerer(says("Okay."), listOf(consult), says("Done.")).run {
            answer(ModelMessage.UserSaid(pasted)).words()
            consultTalk()
        }
        assertTrue(talk.all { it.said.length <= 2_000 }, "${talk.map { it.said.length }}")
        assertEquals(pasted, talk.dropLast(2).joinToString(" ") { it.said })
    }

    @Test
    fun aLongCallKeepsItsOpeningAndItsNewestLinesInsideTheServersLimits() = runTest {
        val turns = List(90) { "Line $it. " + "It still shakes at idle and nobody knows why. ".repeat(6) }
        val answerer = answerer(*Array(90) { says("Reply $it.") }, listOf(consult), says("Done."))
        turns.forEach { answerer.answer(ModelMessage.UserSaid(it)).words() }
        val talk = answerer.consultTalk()
        assertTrue(talk.size <= 80, "${talk.size} lines")
        assertTrue(talk.sumOf { it.said.length } <= 16_000, "${talk.sumOf { it.said.length }} characters")
        assertEquals(listOf("Line 0.", "Reply 0."), talk.take(2).map { it.said.split(' ').take(2).joinToString(" ") })
        assertEquals(listOf("Reply 89.", askedDeeper), talk.takeLast(2).map { it.said })
        assertTrue(talk.none { it.said.startsWith("Line 40.") })
    }
}
