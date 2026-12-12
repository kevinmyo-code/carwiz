package app.otto.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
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
                onGarage = { taps += "garage" },
                onSettings = { taps += "settings" },
            )
        }
    }

    @Test
    fun itAsksTheUserToSetUpTheirFirstCarWithOtto() {
        show()
        compose.onNodeWithText("Set up your first car").assertExists()
        compose.onNodeWithText("DO IT WITH OTTO").assertExists()
    }

    @Test
    fun callOttoStartsACall() {
        show()
        compose.onNodeWithText("Call Otto").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun chatWithOttoStartsAChat() {
        show()
        compose.onNodeWithText("Chat with Otto").performClick()
        assertEquals(listOf("chat"), taps)
    }

    @Test
    fun theGarageAndSettingsStayOneTapAway() {
        show()
        compose.onNodeWithText("Open the garage").performClick()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(listOf("garage", "settings"), taps)
    }
}
