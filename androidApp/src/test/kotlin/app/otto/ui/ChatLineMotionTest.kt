package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h600dp-mdpi")
class ChatLineMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val card = android.graphics.Color.WHITE
    private val first = TranscriptLine(Who.Otto, "Otto here.")
    private var lines by mutableStateOf(listOf(first))

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Box(Modifier.fillMaxSize().background(OttoTheme.colors.callPage)) { CallTranscript(lines, remember { Thumbnails() }, emptyList(), Modifier.fillMaxSize()) }
                }
            }
        }
        compose.pass(500)
    }

    private fun add(line: TranscriptLine) = compose.change { lines = lines + line }

    private fun firstBubble(): Int = compose.activity.screen("chat-line").run { (0 until height).first { getPixel(40, it) == card } }

    private fun newestShade(): Int = compose.activity.screen("chat-line").run { getPixel(330, height - 20) }

    @Test
    fun aNewLineFadesInWhileTheOlderLinesSlideUpWithoutAJump() {
        show()
        val stood = firstBubble()
        add(TranscriptLine(Who.User, "The engine light came on."))
        val path = List(20) { firstBubble().also { compose.frames(1) } }
        assertTrue(abs(path.first() - stood) < 20, "the older line jumped from $stood to ${path.first()}")
        assertEquals(path.sortedDescending(), path)
        assertTrue(path.last() < stood - 40)
        assertEquals(OttoColors.Light.sunk.red, androidx.compose.ui.graphics.Color(newestShade()).red)
    }

    @Test
    fun lineAfterLineInAHurryNeverJumps() {
        show()
        var last = firstBubble()
        repeat(3) {
            add(TranscriptLine(Who.User, "Line $it"))
            repeat(5) {
                val now = firstBubble()
                assertTrue(now <= last && last - now < 45, "from $last to $now")
                last = now
                compose.frames(1)
            }
        }
    }

    @Test
    fun aLineThatGrowsWhileItIsSpokenDoesNotAnimate() {
        show()
        compose.change { lines = listOf(first.copy(text = "Otto here. ".repeat(12))) }
        val now = firstBubble()
        compose.pass(400)
        assertEquals(now, firstBubble())
    }

    @Test
    fun withAnimationsOffANewLineAppears() {
        show(still = true)
        add(TranscriptLine(Who.User, "The engine light came on."))
        val now = firstBubble()
        compose.pass(400)
        assertEquals(now, firstBubble())
    }
}
