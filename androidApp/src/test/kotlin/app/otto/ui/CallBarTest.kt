package app.otto.ui

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.HoldCause
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CallBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tappingTheBarReturnsToTheCall() {
        var returned = 0
        compose.setContent { OttoTheme { CallBar(callLook(CallState.Thinking), { "1:05" }, onReturn = { returned++ }) } }
        compose.onNodeWithText("On a call with Otto. Tap to return").performClick()
        assertEquals(1, returned)
    }

    @Test
    fun theBarSaysWhatOttoIsDoingAndForHowLong() {
        compose.setContent { OttoTheme { CallBar(callLook(CallState.Listening), { "12:40" }, onReturn = {}) } }
        compose.onNodeWithText("Listening 12:40").assertExists()
    }

    @Test
    fun theBarSaysWhenTheCallIsOnHold() {
        val held = CallScreenState(CallState.Listening, emptyList(), AudioMode.Speaker, length = { Duration.ZERO }, hold = HoldCause.LossTransient)
        compose.setContent { OttoTheme { CallBar(callLook(held), { "3:10" }, onReturn = {}) } }
        compose.onNodeWithText("On hold 3:10").assertExists()
    }

    @Test
    fun theBarSaysWhenTheUserIsMuted() {
        val muted = CallScreenState(CallState.Listening, emptyList(), AudioMode.Speaker, length = { Duration.ZERO }, muted = true)
        compose.setContent { OttoTheme { CallBar(callLook(muted), { "3:10" }, onReturn = {}) } }
        compose.onNodeWithText("Muted 3:10").assertExists()
    }

    private fun assertLeavesRoom(screenHeight: Float) {
        compose.setContent { OttoTheme { CallBar(callLook(CallState.Listening), { "12:40" }, onReturn = {}) } }
        val height = compose.onNodeWithText("On a call with Otto. Tap to return").getUnclippedBoundsInRoot().height.value
        assertTrue(height <= screenHeight * 0.3f, "the call bar takes $height dp of a $screenHeight dp screen")
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 2f)
    fun theBarLeavesRoomOnASmallPhoneAtTheLargestText() = assertLeavesRoom(568f)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi", fontScale = 2f)
    fun theBarLeavesRoomOnACommonPhoneAtTheLargestText() = assertLeavesRoom(780f)
}
