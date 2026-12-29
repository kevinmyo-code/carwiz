package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallCard
import app.otto.voice.CallState
import app.otto.voice.CardDeck
import app.otto.voice.FeedbackType
import app.otto.voice.ReportState
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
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
@Config(qualifiers = "en-rUS-w360dp-h780dp-xhdpi")
class ReportCardRoomTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val typed = mutableListOf<String>()

    private fun leavesRoomForTheKeys(height: Dp, name: String) {
        val chat = CallScreenState(
            CallState.Listening,
            listOf(TranscriptLine(Who.User, "The app keeps losing my adapter"), TranscriptLine(Who.Otto, "Got it: $SUMMARY. Is that the issue?")),
            AudioMode.ChatOnly,
            length = { 84.seconds },
            deck = CardDeck.Empty.showing(CallCard.Report(FeedbackType.Problem, SUMMARY, ReportState.Asking)),
        )
        compose.setContent {
            OttoTheme {
                Box(Modifier.fillMaxSize()) {
                    CallScreen(chat, onType = typed::add, onSwitch = {}, onHangUp = {}, modifier = Modifier.fillMaxWidth().height(height), photoButton = { PhotoButton(onCamera = {}, onGallery = {}) })
                }
            }
        }
        compose.activity.screen("report-room-$name")
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
        val hangUp = compose.onNodeWithText("Hang up").assertIsDisplayed().fetchSemanticsNode()
        assertEquals(hangUp.size.height.toFloat(), hangUp.boundsInRoot.height, "the hang up button is cut")
        compose.onNodeWithText("Send").assertIsDisplayed().performClick()
        assertEquals(listOf(CallCard.Report.SEND_WORDS), typed)
    }

    @Test
    fun withTheKeyboardUp() = leavesRoomForTheKeys(456.dp, "keyboard")

    @Test
    fun withTheKeyboardDown() = leavesRoomForTheKeys(708.dp, "no-keyboard")

    @Test
    fun onASmallPhone() = leavesRoomForTheKeys(570.dp, "small")

    @Test
    @Config(fontScale = 1.5f)
    fun withLargeText() = leavesRoomForTheKeys(708.dp, "large-text")

    private companion object {
        const val SUMMARY = "the app keeps disconnecting from your adapter after a few minutes of driving, and you have to unplug it and plug it back in"
    }
}
