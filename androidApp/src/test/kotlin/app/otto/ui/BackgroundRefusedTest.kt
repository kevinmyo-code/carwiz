package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class BackgroundRefusedTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theNoticeIsABannerWithAOneAndAHalfDpLineBorderInsideTheGutter() {
        compose.setContent {
            OttoTheme(dark = true) {
                Box(Modifier.background(OttoTheme.colors.page)) { BackgroundRefusedNotice(Modifier.testTag("notice")) }
            }
        }
        val screen = compose.activity.screen("background-refused-dark")
        val notice = compose.onNodeWithTag("notice").fetchSemanticsNode().boundsInWindow
        val middle = notice.center.y.toInt()
        val leftEdge = (0..GUTTER_PX + BORDER_PX).map { hex(screen.getPixel(notice.left.toInt() + it, middle)) }
        assertEquals(List(GUTTER_PX) { page } + List(BORDER_PX) { line } + page, leftEdge)
    }

    private val page = hex(OttoColors.Dark.page.toArgb())
    private val line = hex(OttoColors.Dark.line.toArgb())

    private fun hex(argb: Int) = Integer.toHexString(argb)

    private companion object {
        const val GUTTER_PX = 32
        const val BORDER_PX = 3
    }
}
