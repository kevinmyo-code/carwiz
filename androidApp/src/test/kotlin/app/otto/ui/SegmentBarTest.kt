package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class SegmentBarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val colors = OttoColors.Light

    private fun show(lights: List<SegmentLight>) = compose.setContent {
        OttoTheme(dark = false) {
            Box(Modifier.testTag("bar").width(188.dp).background(OttoTheme.colors.card)) {
                SegmentBar(SegmentRow.LiveGauge, lights)
            }
        }
    }

    private fun colorAt(x: Int): Color {
        val bar = compose.onNodeWithTag("bar").fetchSemanticsNode().boundsInWindow
        val screen = compose.activity.screen("segment-bar")
        return Color(screen.getPixel(bar.left.toInt() + x, bar.center.y.toInt()))
    }

    private fun colorsAcross(): List<Color> = List(SegmentRow.LiveGauge.count) { segment -> colorAt(segment * 16 + 6) }

    @Test
    fun twelveSegmentsShareTheRowEquallyWithFourDpGaps() {
        show(List(12) { SegmentLight.Lit })
        assertEquals(colors.ink, colorAt(6))
        assertEquals(colors.card, colorAt(13))
        assertEquals(colors.ink, colorAt(16 + 6))
    }

    @Test
    fun eachSegmentTakesTheFillOfItsLight() {
        show(listOf(SegmentLight.Lit, SegmentLight.Lit, SegmentLight.Overdue) + List(9) { SegmentLight.Unlit })
        assertEquals(listOf(colors.ink, colors.ink, colors.warning) + List(9) { colors.segmentOff }, colorsAcross())
    }

    @Test
    fun litSegmentsLightTheFirstOnes() {
        assertEquals(listOf(SegmentLight.Lit, SegmentLight.Lit, SegmentLight.Unlit), litSegments(2, 3))
    }

    @Test
    fun aBarRefusesTheWrongNumberOfLights() {
        assertFailsWith<IllegalArgumentException> { show(List(11) { SegmentLight.Lit }) }
    }
}
