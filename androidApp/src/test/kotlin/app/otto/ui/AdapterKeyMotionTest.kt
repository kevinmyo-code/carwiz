package app.otto.ui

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
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import app.otto.garage.AdapterLamp
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PX = 4

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w100dp-h100dp-xxxhdpi")
class AdapterKeyMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val colors = OttoColors.Light
    private var lamp by mutableStateOf(AdapterLamp.Waiting)

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(first: AdapterLamp = AdapterLamp.Waiting, still: Boolean = false) {
        lamp = first
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Box(Modifier.size(48.dp).background(Color.White)) { AdapterLampButton(lamp, onClick = {}) }
                }
            }
        }
        compose.frames(2)
    }

    private inner class Key {
        private val image = compose.activity.screen("adapter-key")
        private fun at(x: Float, y: Float) = Color(image.getPixel(((12 + x) * PX).toInt(), ((12 + y) * PX).toInt()))
        val body = at(12f, 13f)
        val inner = at(15f, 7.2f)
        val outer = at(15f, 4f)
        val lamp = at(1.5f, 1.5f)
    }

    private fun Color.isAbout(other: Color) = abs(red - other.red) < 0.04f

    private fun assertAbout(expected: Color, actual: Color) = assertTrue(actual.isAbout(expected), "expected $expected but was $actual")

    @Test
    fun theInnerArcLightsThenTheOuterOneThenBothRestWithTheLampOff() {
        show()
        with(Key()) {
            assertAbout(colors.muted, body)
            assertEquals(inner, outer)
            assertTrue(inner.red > 0.8f, "the arcs start at $inner")
            assertEquals(Color.White, lamp)
        }
        compose.pass(530)
        with(Key()) {
            assertAbout(colors.muted, inner)
            assertTrue(outer.red > 0.8f, "the outer arc is $outer")
        }
        compose.pass(500)
        assertAbout(colors.muted, Key().outer)
        compose.pass(750)
        assertTrue(Key().inner.red > 0.8f && Key().outer.red > 0.8f)
        compose.pass(530)
        assertAbout(colors.muted, Key().inner)
    }

    @Test
    fun whenItConnectsBothArcsStayLitInInkAndTheLampFadesIn() {
        show()
        compose.change { lamp = AdapterLamp.Connected }
        compose.pass(60)
        val halfway = Key().lamp
        assertTrue(halfway != Color.White && !halfway.isAbout(colors.ink), "the lamp is $halfway")
        repeat(3) {
            compose.pass(700)
            with(Key()) { listOf(body, inner, outer, lamp).forEach { assertAbout(colors.ink, it) } }
        }
    }

    @Test
    fun aKeyThatIsConnectedWhenHomeOpensDoesNotMove() {
        show(first = AdapterLamp.Connected)
        with(Key()) { listOf(body, inner, outer, lamp).forEach { assertAbout(colors.ink, it) } }
    }

    @Test
    fun anAdapterThatStopsLeavesTheKeyLitInMutedWithNoLamp() {
        show()
        compose.pass(300)
        compose.change { lamp = AdapterLamp.Stopped }
        compose.pass(400)
        with(Key()) {
            listOf(body, inner, outer).forEach { assertAbout(colors.muted, it) }
            assertEquals(Color.White, lamp)
        }
    }

    @Test
    fun withAnimationsOffTheWaitingKeyIsMutedWithItsLamp() {
        show(still = true)
        repeat(3) {
            with(Key()) { listOf(body, inner, outer, lamp).forEach { assertAbout(colors.muted, it) } }
            compose.pass(500)
        }
        compose.change { lamp = AdapterLamp.Connected }
        with(Key()) { listOf(body, inner, outer, lamp).forEach { assertAbout(colors.ink, it) } }
    }
}
