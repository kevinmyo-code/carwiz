package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import app.otto.garage.TracePoint
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val A_SECOND = 1.0 / 300

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h300dp-mdpi")
class LiveMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val colors = OttoColors.Light
    private var trace by mutableStateOf(readings(0.2, 0.2, 0.2))
    private var lit by mutableStateOf(3)

    private fun readings(vararg ys: Double?, age: Double = 0.0) = ys.mapIndexed { index, y -> TracePoint(1 - (ys.lastIndex - index) * A_SECOND - age, y) }

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Column(Modifier.fillMaxSize().background(OttoTheme.colors.card)) {
                        LiveTrace(trace, 200.dp, 3.dp)
                        SegmentBar(SegmentRow.LiveGauge, litSegments(lit, SegmentRow.LiveGauge.count))
                    }
                }
            }
        }
        compose.frames(2)
    }

    private fun arrive(vararg ys: Double?, age: Double = 0.0) = compose.change { trace = readings(*ys, age = age) }

    private fun tip(): Int = compose.activity.screen("live-motion").run { (0 until 200).first { y -> (350 until 360).any { x -> Color(getPixel(x, y)).red < 0.4f } } }

    private fun segment(index: Int): Color = Color(compose.activity.screen("live-motion").getPixel(index * 30 + 12, 200 + 4))

    @Test
    fun theNewestPointGlidesToItsPlaceOverTheTimeBetweenReadings() {
        show()
        val low = tip()
        arrive(0.2, 0.2, 0.2, 0.9)
        assertTrue(tip() > low - 15, "it jumped from $low to ${tip()}")
        compose.pass(500)
        val halfway = tip()
        assertTrue(halfway in 60..110, "halfway it is at $halfway")
        compose.pass(600)
        assertTrue(tip() < 30, "it ends at ${tip()}")
    }

    @Test
    fun theSameReadingsShownAgainDoNotStopTheGlide() {
        show()
        arrive(0.2, 0.2, 0.2, 0.9)
        compose.pass(400)
        arrive(0.2, 0.2, 0.2, 0.9, age = 0.0005)
        compose.pass(620)
        assertTrue(tip() < 30, "it is at ${tip()}")
    }

    @Test
    fun aReadingThatComesWhileItGlidesTakesOverFromThere() {
        show()
        arrive(0.2, 0.2, 0.2, 0.9)
        compose.pass(400)
        val before = tip()
        arrive(0.2, 0.2, 0.2, 0.9, 0.9)
        assertTrue(tip() in before - 20..before + 2, "from $before to ${tip()}")
        compose.pass(1_100)
        assertTrue(tip() < 30)
    }

    @Test
    fun aGapStaysAGap() {
        val glide = TraceGlide.settled(readings(0.2, 0.4)).turnedTo(readings(0.2, 0.4, null))
        assertEquals(listOf(0.2, 0.4, null), List(3) { glide.at(it).y })
        val after = glide.turnedTo(readings(0.2, 0.4, null, 0.8))
        assertEquals(listOf(0.2, 0.4, null, 0.8), List(4) { after.at(it).y })
    }

    @Test
    fun aTraceFromOtherReadingsShowsAtOnce() {
        val next = readings(0.9, 0.1, 0.5, 0.3, 0.7)
        val glide = TraceGlide.settled(readings(0.2, 0.4)).turnedTo(next)
        assertEquals(next, List(5) { glide.at(it) })
    }

    @Test
    fun aGaugeSegmentFadesToItsNewState() {
        show()
        assertEquals(colors.segmentOff, segment(4))
        compose.change { lit = 5 }
        compose.pass(32)
        assertTrue(segment(4) != colors.segmentOff && segment(4) != colors.ink, "the segment is ${segment(4)}")
        compose.pass(200)
        assertEquals(colors.ink, segment(4))
    }

    @Test
    fun withAnimationsOffTheLineStepsAndTheGaugeChangesAtOnce() {
        show(still = true)
        arrive(0.2, 0.2, 0.2, 0.9)
        assertTrue(tip() < 30)
        compose.change { lit = 5 }
        assertEquals(colors.ink, segment(4))
    }
}
