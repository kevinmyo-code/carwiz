package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h400dp-mdpi")
class ToastMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var note by mutableStateOf<String?>(null)
    private var undos = 0
    private var behind = 0

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        Box(Modifier.fillMaxSize().clickable { behind++ })
                        ToastHost(note, Modifier.align(Alignment.BottomCenter)) { UndoToast(it, "Undo", key = it, shownFor = 2.seconds, onUndo = { undos++ }, onGone = { note = null }) }
                    }
                }
            }
        }
        compose.frames(2)
    }

    private fun say(words: String?) = compose.change { note = words }

    private fun image() = compose.activity.screen("toast-motion")

    private fun toastTop(): Int = image().run { (0 until height).firstOrNull { getPixel(180, it) != android.graphics.Color.WHITE } ?: height }

    private fun shade(): Color = image().run { Color(getPixel(180, height - 30)) }

    @Test
    fun theToastRisesAndFadesIn() {
        show()
        say("Note forgotten")
        compose.pass(48)
        val early = toastTop()
        assertNotEquals(OttoColors.Light.ink, shade())
        compose.pass(300)
        assertTrue(toastTop() < early, "it stands at ${toastTop()} and stood at $early")
        assertEquals(OttoColors.Light.ink, shade())
    }

    @Test
    fun itsTimeOnScreenStartsWhenItHasArrivedAndThenItSinksAndFades() {
        show()
        say("Note forgotten")
        compose.pass(2_180)
        assertEquals("Note forgotten", note)
        val top = toastTop()
        compose.pass(100)
        assertEquals(null, note)
        compose.frames(1)
        assertNotEquals(Color.White, shade())
        assertTrue(toastTop() >= top)
        compose.pass(250)
        assertEquals(Color.White, shade())
    }

    @Test
    fun aToastOnItsWayOutTakesNoTapsAndAScreenReaderDoesNotSeeIt() {
        show()
        say("Note forgotten")
        compose.pass(500)
        say(null)
        assertNotEquals(Color.White, shade())
        compose.onNodeWithText("Note forgotten").assertDoesNotExist()
        compose.onRoot().performTouchInput { click(Offset(300f, height - 45f)) }
        assertEquals(0, undos)
    }

    @Test
    fun aTapOnTheWordsReachesTheScreenBehindTheToast() {
        show()
        say("Note forgotten")
        compose.pass(500)
        compose.onRoot().performTouchInput { click(Offset(60f, height - 45f)) }
        assertEquals(1, behind)
    }

    @Test
    fun withAnimationsOffItAppearsAndGoesAtOnce() {
        show(still = true)
        say("Note forgotten")
        assertEquals(OttoColors.Light.ink, shade())
        say(null)
        assertEquals(Color.White, shade())
        say("Note forgotten")
        compose.pass(1_900)
        assertEquals("Note forgotten", note)
        compose.pass(150)
        assertEquals(null, note)
    }
}
