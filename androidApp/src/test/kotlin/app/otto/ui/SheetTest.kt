package app.otto.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private fun show(lines: Int = 1) = compose.setContent {
        OttoTheme {
            Sheet(
                title = "Delete Weekend truck?",
                onDismiss = { taps += "dismiss" },
                buttons = { MainButton("Delete", { taps += "delete" }) },
            ) {
                repeat(lines) { Muted("Its scans and code history are deleted too.") }
            }
        }
    }

    @Test
    fun aTapOnTheSheetKeepsItOpen() {
        show()
        compose.onNodeWithText("Its scans and code history are deleted too.").performClick()
        assertEquals(emptyList(), taps)
    }

    @Test
    fun aTapAboveTheSheetClosesIt() {
        show()
        compose.onNodeWithText("Delete Weekend truck?").performTouchInput { click(Offset(centerX, -200f)) }
        assertEquals(listOf("dismiss"), taps)
    }

    @Test
    fun theFootButtonsAct() {
        show()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf("delete"), taps)
    }

    @Test
    fun theFootButtonsStayInViewWhenTheContentScrolls() {
        show(lines = 60)
        compose.onNodeWithText("Delete").assertIsDisplayed()
    }

    @Test
    fun talkBackCanCloseTheSheetFromTheScrim() {
        show()
        compose.onNode(hasContentDescription("Close sheet") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(listOf("dismiss"), taps)
    }
}
