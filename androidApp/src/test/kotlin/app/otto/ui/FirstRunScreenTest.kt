package app.otto.ui

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FirstRunScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private fun show() = compose.setContent {
        OttoTheme {
            FirstRunScreen(
                onCall = { taps += "call" },
                onChat = { taps += "chat" },
                onAddCar = { taps += "add car" },
                onSettings = { taps += "settings" },
                onShown = {},
            )
        }
    }

    @Test
    fun itAsksTheUserToSetUpTheirFirstCarWithOtto() {
        show()
        compose.onNodeWithText("Set up your first car").assertExists()
        compose.onNodeWithText("Do it with Otto").assertExists()
    }

    @Test
    fun callOttoStartsACall() {
        show()
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun theTrainingDefaultIsStatedUnderTheCallButton() {
        show()
        val notice = compose.onNodeWithText("Otto keeps a text transcript of your calls to get better. No audio. Turn it off in Settings.")
        notice.assertExists()
        val call = compose.onNodeWithText("Call Otto").getUnclippedBoundsInRoot()
        val chat = compose.onNodeWithText("Chat with Otto").getUnclippedBoundsInRoot()
        val shown = notice.getUnclippedBoundsInRoot()
        assertTrue(shown.top >= call.bottom && shown.bottom <= chat.top, "notice at $shown, call at $call, chat at $chat")
    }

    @Test
    fun chatWithOttoStartsAChat() {
        show()
        compose.onNodeWithText("Chat with Otto").performClick()
        assertEquals(listOf("chat"), taps)
    }

    @Test
    fun addingTheCarByHandAndSettingsStayOneTapAway() {
        show()
        compose.onNodeWithText("Add the car yourself").performClick()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf("add car", "settings"), taps)
    }
}
