package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallCard
import app.otto.voice.CallState
import app.otto.voice.CardDeck
import app.otto.voice.FeedbackType
import app.otto.voice.ReportState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w390dp-h900dp-xhdpi")
class ReportCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val typed = mutableListOf<String>()

    private fun show(state: ReportState, mode: AudioMode = AudioMode.Speaker, dark: Boolean = false) {
        val deck = CardDeck.Empty.showing(CallCard.Report(FeedbackType.Problem, "The map freezes when you rotate your phone", state))
        compose.setContent {
            OttoTheme(dark) {
                CallScreen(CallScreenState(CallState.Listening, emptyList(), mode, length = { 84.seconds }, deck = deck), onType = typed::add, onSwitch = {}, onHangUp = {}, Modifier.fillMaxSize())
            }
        }
    }

    private fun shot(name: String, dark: Boolean = false) =
        compose.activity.screen("report-card-$name-${if (dark) "dark" else "light"}").assertShows((if (dark) OttoColors.Dark else OttoColors.Light).card)

    @Test
    fun aTapOnSendAnswersOttosQuestion() {
        show(ReportState.Asking)
        shot("asking")
        compose.onNodeWithText("Not sent yet").assertIsDisplayed()
        compose.onNodeWithText("Send").performClick()
        assertEquals(listOf(CallCard.Report.SEND_WORDS), typed)
    }

    @Test
    fun theCardAlsoAsksInAChat() {
        show(ReportState.Asking, AudioMode.ChatOnly)
        shot("chat")
        compose.onNodeWithText("Send").performClick()
        assertEquals(listOf(CallCard.Report.SEND_WORDS), typed)
    }

    @Test
    fun aReportOnItsWayCannotBeSentTwice() {
        show(ReportState.Sending)
        compose.onNodeWithText("The map freezes when you rotate your phone").assertIsDisplayed()
        compose.onNode(hasClickAction() and hasText("Sending")).assertIsNotEnabled()
    }

    @Test
    fun aSentReportSaysSoAndOffersNoSend() {
        show(ReportState.Sent, dark = true)
        shot("sent", dark = true)
        compose.onNodeWithText("Sent").assertIsDisplayed()
        compose.onNodeWithText("Send").assertDoesNotExist()
    }

    @Test
    fun aSavedReportIsNotCalledSent() {
        show(ReportState.Saved)
        compose.onNodeWithText("Otto sends it when you're back online.").assertIsDisplayed()
        compose.onNodeWithText("Sent").assertDoesNotExist()
    }
}
