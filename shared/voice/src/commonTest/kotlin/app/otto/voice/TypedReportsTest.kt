package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class TypedReportsTest {
    private val log = mutableListOf<String>()

    @Test
    fun aTypedProblemIsSentAsTheUserTypedItWithNoTurns() {
        val report = TypedReports.of(FeedbackType.Problem, "  The adapter drops after a minute.\n")

        assertEquals(Feedback.Problem("The adapter drops after a minute.", "The adapter drops after a minute.", turnMarks = emptyList()), report)
    }

    @Test
    fun aTypedIdeaIsASuggestion() {
        val report = TypedReports.of(FeedbackType.Suggestion, "Show the fuel economy.")

        assertEquals(Feedback.Suggestion("Show the fuel economy.", "Show the fuel economy."), report)
    }

    @Test
    fun blankTextIsNothingToSend() {
        assertNull(TypedReports.of(FeedbackType.Problem, ""))
        assertNull(TypedReports.of(FeedbackType.Suggestion, " \n\t "))
    }

    @Test
    fun longTextIsCutToWhatTheBackendTakes() {
        val report = checkNotNull(TypedReports.of(FeedbackType.Problem, "a".repeat(FeedbackTool.USER_SAID_CHARS + 50)))

        assertEquals(FeedbackAsked.SUMMARY_CHARS, report.summary.length)
        assertEquals(FeedbackTool.USER_SAID_CHARS, report.userSaid.length)
    }

    @Test
    fun aSentReportSaysSoInTheLog() = runTest {
        val box = FakeFeedbackBox()
        val report = checkNotNull(TypedReports.of(FeedbackType.Suggestion, "Show the oil life."))

        assertEquals(FeedbackSent.Sent, TypedReports(box, log::add).send(report))
        assertEquals(listOf(report), box.sent)
        assertEquals(listOf("typed report sent type=suggestion"), log)
    }

    @Test
    fun aVinInATypedReportIsHiddenBeforeItIsSent() {
        val report = checkNotNull(TypedReports.of(FeedbackType.Problem, "It misread 1HGCM82633A004352."))

        assertEquals(listOf("It misread [VIN].", "It misread [VIN]."), listOf(report.summary, report.userSaid))
    }

    @Test
    fun aBoxThatThrowsIsAFailedSendNotACrash() = runTest {
        val box = FeedbackBox { throw IllegalStateException("socket closed") }
        val report = checkNotNull(TypedReports.of(FeedbackType.Problem, "It froze."))

        assertEquals(FeedbackSent.Failed("IllegalStateException"), TypedReports(box, log::add).send(report))
        assertEquals(listOf("typed report not_sent type=problem cause=IllegalStateException"), log)
    }

    @Test
    fun aRefusedSendIsFailedWithTheBoxCause() = runTest {
        val report = checkNotNull(TypedReports.of(FeedbackType.Problem, "It froze."))

        assertEquals(FeedbackSent.Failed("http_503"), TypedReports(FakeFeedbackBox({ FeedbackSent.Failed("http_503") }), log::add).send(report))
    }
}
