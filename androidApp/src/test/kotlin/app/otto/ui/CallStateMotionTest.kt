package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoTheme
import app.otto.voice.CallState
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h300dp-mdpi")
class CallStateMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf<CallState>(CallState.Listening)

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false, width: Dp = 360.dp) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Box(Modifier.size(width, 300.dp).background(OttoTheme.colors.callPage)) { CallStateBlock(callLook(state), hint = null) }
                }
            }
        }
        compose.frames(2)
    }

    private fun become(next: CallState) = compose.change { state = next }

    private fun image(): Bitmap = compose.activity.screen("call-state")

    private fun dial(): List<Int> = image().box(272, 8, 344, 72)

    private fun word(): List<Int> = image().box(16, 8, 200, 72)

    private fun meter(): List<Float> {
        val image = image()
        val row = (80 until 130).first { y -> image.getPixel(28, y) != jade }
        val middle = row + 3
        return List(SegmentRow.CallMeter.count) { Color(image.getPixel(28 + 13 * it, middle)).red }
    }

    private fun Bitmap.box(left: Int, top: Int, right: Int, bottom: Int) = (top until bottom).flatMap { y -> (left until right).map { x -> getPixel(x, y) } }

    private val jade = android.graphics.Color.rgb(0x1E, 0x84, 0x69)

    @Test
    fun theDialTurnsOnlyWhileOttoThinks() {
        show()
        val rest = dial()
        assertTrue(rest.any { it != jade }, "no dial is drawn")
        compose.pass(700)
        assertEquals(rest, dial())
        become(CallState.Thinking)
        compose.pass(400)
        val turned = dial()
        assertFalse(turned == rest)
        compose.pass(1_000)
        assertFalse(dial() == turned)
    }

    @Test
    fun theDialRestsBetweenTurnsAndTurnsAgain() {
        show()
        val rest = dial()
        become(CallState.Thinking)
        compose.pass(1_850)
        assertEquals(rest, dial())
        compose.pass(400)
        assertFalse(dial() == rest)
    }

    @Test
    fun theDialEasesBackToRestWhenHeStopsThinking() {
        show()
        val rest = dial()
        become(CallState.Thinking)
        compose.pass(500)
        become(CallState.Speaking)
        compose.pass(100)
        assertFalse(dial() == rest)
        compose.pass(300)
        assertEquals(rest, dial())
    }

    @Test
    fun theWordCrossFadesButAScreenReaderHearsTheNewOneAtOnce() {
        show()
        val listening = word()
        become(CallState.Thinking)
        compose.onNodeWithText("Thinking").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onNodeWithText("Listening").assertDoesNotExist()
        compose.pass(48)
        val between = word()
        compose.pass(400)
        val thinking = word()
        assertFalse(between == listening)
        assertFalse(between == thinking)
        compose.pass(400)
        assertEquals(thinking, word())
    }

    @Test
    fun theMeterEasesToItsNewLevelsInsteadOfJumping() {
        show()
        compose.pass(784)
        val before = meter()
        become(CallState.Dropped)
        val first = meter()
        assertTrue(before.zip(first).all { (old, new) -> abs(old - new) < 0.15f }, "$before then $first")
        assertTrue(first.max() - first.min() > 0.2f, "the lit segments jumped to $first")
        compose.pass(300)
        val after = meter()
        assertTrue(after.max() - after.min() < 0.02f, "$after")
    }

    @Test
    fun whereTheWordAndTheDialDoNotFitSideBySideTheDialGoes() {
        show(width = 280.dp)
        assertTrue(image().box(232, 8, 280, 80).all { it == jade }, "a dial is drawn beside a wide word")
    }

    @Test
    fun withAnimationsOffTheDialRestsAndTheWordAndMeterChangeAtOnce() {
        show(still = true)
        val rest = dial()
        become(CallState.Thinking)
        val word = word()
        val meter = meter()
        assertEquals(rest, dial())
        compose.pass(500)
        assertEquals(rest, dial())
        assertEquals(word, word())
        assertEquals(meter, meter())
        assertTrue(meter[4] > 0.9f, "$meter")
    }
}
