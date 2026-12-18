package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.MicAccess
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class CallScreenKeyboardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var room by mutableStateOf(KEYBOARD_DOWN)

    private val longChat = CallScreenState(
        CallState.Listening,
        List(8) { TranscriptLine(if (it % 2 == 0) Who.Otto else Who.User, "Line $it about the catalyst code.") } + TranscriptLine(Who.Otto, NEWEST),
        AudioMode.ChatOnly,
        length = { 84.seconds },
    )

    private fun showChatWithTheMicDenied() = compose.setContent {
        OttoTheme(dark = false) {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                Box(Modifier.fillMaxWidth().height(room)) {
                    CallScreen(
                        state = longChat,
                        onType = {},
                        onSwitch = {},
                        onHangUp = {},
                        mic = MicAccess.InSettings,
                        callTime = { "1:24" },
                        photoButton = { PhotoButton(onCamera = {}, onGallery = {}) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    private fun bounds(text: String): Rect = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot

    private fun fieldBounds(): Rect = compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot

    private fun Float.toDp(): Dp = with(compose.density) { toDp() }

    @Test
    fun theKeyboardLeavesTheNewestLineTheFieldAndAFullSizeHangUpPill() {
        showChatWithTheMicDenied()
        compose.activity.screen("call-keyboard-down-light")
        val hangUpBefore = bounds(HANG_UP)
        room = KEYBOARD_UP
        compose.waitForIdle()
        compose.activity.screen("call-keyboard-light")

        compose.onNodeWithText(NEWEST).assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
        assertTrue(bounds(NEWEST).bottom <= fieldBounds().top, "newest line ${bounds(NEWEST)} under the field ${fieldBounds()}")
        assertTrue(fieldBounds().height.toDp() >= 56.dp, "field ${fieldBounds().height.toDp()}")
        assertEquals(hangUpBefore.size, bounds(HANG_UP).size)
        assertTrue(bounds(HANG_UP).bottom.toDp() <= KEYBOARD_UP, "hang-up pill ${bounds(HANG_UP)}")
        compose.onNodeWithText("Listening").assertExists()
    }

    private companion object {
        val KEYBOARD_DOWN = 708.dp
        val KEYBOARD_UP = 456.dp
        const val HANG_UP = "Hang up"
        const val NEWEST = "Is the car safe to drive? Yes, for now."
    }
}
