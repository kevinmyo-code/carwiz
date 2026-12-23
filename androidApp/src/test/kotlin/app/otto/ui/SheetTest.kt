package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h568dp-xhdpi")
class SheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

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

    private fun showInk(height: Dp) = compose.setContent {
        OttoTheme {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                Sheet(title = "Delete Weekend truck?", onDismiss = {}, buttons = { MainButton("Delete", {}) }) {
                    Spacer(Modifier.fillMaxWidth().height(height).background(Color.Black))
                    Muted("The end")
                }
            }
        }
    }

    private fun colorAboveTheButtons(by: Dp): Int {
        val image = compose.activity.screenWithSheet("sheet-more-below")
        val buttons = compose.onNodeWithText("Delete").getUnclippedBoundsInRoot().top
        return image.getPixel(image.width / 2, with(compose.density) { (buttons - by).roundToPx() })
    }

    @Test
    fun contentThatGoesOnFadesAboveTheButtonsUntilItsEnd() {
        showInk(height = 900.dp)
        assertNotEquals(Color.Black.toArgb(), colorAboveTheButtons(by = 2.dp))
        compose.onNodeWithText("The end").performScrollTo()
        compose.onNodeWithText("The end").performTouchInput { swipeUp(startY = centerY, endY = centerY - 200f) }
        compose.waitForIdle()
        assertEquals(Color.Black.toArgb(), colorAboveTheButtons(by = 60.dp))
    }

    @Test
    fun contentThatFitsDoesNotFade() {
        showInk(height = 100.dp)
        assertEquals(Color.Black.toArgb(), colorAboveTheButtons(by = 60.dp))
    }
}
