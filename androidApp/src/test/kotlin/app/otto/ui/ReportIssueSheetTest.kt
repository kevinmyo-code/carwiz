package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.theme.OttoTheme
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReportIssueSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val delivered = mutableListOf<Feedback>()
    private val answers = ArrayDeque<FeedbackSent>()
    private var hold: CompletableDeferred<Unit>? = null
    private var talks = 0

    private fun show() {
        val viewModel = ReportIssueViewModel { report ->
            delivered += report
            hold?.await()
            answers.removeFirst()
        }
        viewModel.open()
        compose.setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            OttoTheme {
                ReportIssueSheet(state, ReportIssueActions({ talks++ }, viewModel::type, viewModel::edit, viewModel::send, viewModel::close))
            }
        }
    }

    private fun typeIt(words: String) {
        compose.onNodeWithText("Write").performClick()
        compose.onNode(hasSetTextAction()).performTextInput(words)
    }

    @Test
    fun reportingOffersATalkWithOttoOrATypedNote() {
        show()
        compose.onNodeWithText("By voice or in writing").assertExists()
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(1, talks)
    }

    @Test
    fun sendStaysOffUntilSomethingIsTyped() {
        show()
        compose.onNodeWithText("Write").performClick()
        compose.onNodeWithText("Send").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("   ")
        compose.onNodeWithText("Send").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("It froze")
        compose.onNodeWithText("Send").assertIsEnabled()
    }

    @Test
    fun aTypedIdeaIsSentAsTypedAndThanked() {
        answers += FeedbackSent.Sent
        show()
        compose.onNodeWithText("Write").performClick()
        compose.onNodeWithText("Idea").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Show the oil life")
        compose.onNodeWithText("Send").performClick()
        compose.onNodeWithText("Sent. Thanks.").assertExists()
        assertEquals(listOf<Feedback>(Feedback.Suggestion("Show the oil life", "Show the oil life")), delivered)
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Sent. Thanks.").assertDoesNotExist()
    }

    @Test
    fun aProblemIsTheKindUnlessTheUserPicksIdea() {
        answers += FeedbackSent.Sent
        show()
        typeIt("The adapter drops")
        compose.onNodeWithText("Send").performClick()
        assertEquals(listOf<Feedback>(Feedback.Problem("The adapter drops", "The adapter drops", emptyList())), delivered)
    }

    @Test
    fun aReportThatDidNotArriveSaysSoAndKeepsTheWordsForATryAgain() {
        answers += FeedbackSent.Failed("network")
        answers += FeedbackSent.Sent
        show()
        typeIt("It froze")
        compose.onNodeWithText("Send").performClick()
        compose.onNodeWithText("Not sent. Check your connection and try again.").assertExists()
        compose.onNodeWithText("It froze").assertExists()
        compose.onNodeWithText("Try again").performClick()
        compose.onNodeWithText("Sent. Thanks.").assertExists()
        assertEquals(2, delivered.size)
    }

    @Test
    fun aReportSavedForLaterSaysItIsSavedAndNotSent() {
        answers += FeedbackSent.Saved
        show()
        typeIt("It froze")
        compose.onNodeWithText("Send").performClick()
        compose.onNodeWithText("Otto sends it when you're back online.").assertExists()
        compose.onNodeWithText("Sent. Thanks.").assertDoesNotExist()
    }

    @Test
    fun whileSendingTheSheetCannotBeCancelled() {
        hold = CompletableDeferred()
        answers += FeedbackSent.Sent
        show()
        typeIt("It froze")
        compose.onNodeWithText("Send").performClick()
        compose.onNodeWithText("Sending").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
    }
}
