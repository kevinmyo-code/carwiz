package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoTheme
import app.otto.voice.CallState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val jade = Color(0xFF1E8469)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-mdpi")
class CallStageTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var onCall by mutableStateOf(false)
    private var hangUps = 0

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(block: Boolean = true, still: Boolean = false) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        CallStage(
                            onCall,
                            app = {
                                var count by rememberSaveable { mutableIntStateOf(0) }
                                Column(Modifier.fillMaxSize()) {
                                    Box(Modifier.fillMaxWidth().height(200.dp).clickable { count++ }) { Text("home $count") }
                                    if (block) CallBlock("Call Otto", about = null, onClick = { onCall = true }, Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(200.dp))
                                }
                            },
                            call = { _, _ ->
                                Box(Modifier.fillMaxSize()) {
                                    CallStateBlock(callLook(CallState.Listening), hint = null)
                                    Text("hang up", Modifier.align(Alignment.BottomCenter).clickable { hangUps++ })
                                }
                            },
                        )
                    }
                }
            }
        }
        frames(2)
    }

    private fun frames(count: Int) = compose.frames(count)

    private fun turnTo(next: Boolean) = compose.change { onCall = next }

    private fun tap(x: Float, y: Float) = compose.onRoot().performTouchInput { click(Offset(x, y)) }

    private fun shadeAt(x: Int, y: Int): Color = Color(compose.activity.screen("call-stage").getPixel(x, y))

    @Test
    fun theCallPageGrowsOutOfTheBlockThatWasTapped() {
        show()
        tap(40f, 250f)
        frames(3)
        assertEquals(Color.White, shadeAt(180, 5))
        assertEquals(Color.White, shadeAt(180, 770))
        compose.pass(160)
        assertEquals(Color.White, shadeAt(180, 2))
        assertEquals(jade, shadeAt(180, 440))
        compose.pass(400)
        assertEquals(jade, shadeAt(180, 2))
        assertEquals(jade, shadeAt(2, 777))
        compose.onNodeWithText("Listening").assertIsDisplayed()
    }

    @Test
    fun whileItGrowsTheCallTakesTapsAndTheOldPageIsGoneForAScreenReader() {
        show()
        tap(40f, 250f)
        frames(3)
        compose.onNodeWithText("home", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Listening").assertExists()
        tap(180f, 770f)
        assertEquals(1, hangUps)
    }

    @Test
    fun hangingUpFoldsIntoTheBlockAndHomeTakesTapsAtOnce() {
        show()
        turnTo(true)
        compose.pass(500)
        turnTo(false)
        assertEquals(jade, shadeAt(180, 440))
        compose.onNodeWithText("Listening").assertDoesNotExist()
        tap(180f, 100f)
        compose.pass(400)
        assertEquals(Color.White, shadeAt(180, 2))
        assertEquals(Color.White, shadeAt(180, 440))
        assertEquals(jade, shadeAt(40, 250))
        compose.onNodeWithText("home 1").assertIsDisplayed()
    }

    @Test
    fun homeKeepsItsPlaceThroughACall() {
        show()
        tap(180f, 100f)
        turnTo(true)
        compose.pass(500)
        turnTo(false)
        compose.pass(500)
        compose.onNodeWithText("home 1").assertIsDisplayed()
    }

    @Test
    fun withNoControlOnScreenTheCallPageFadesInAndOutInPlace() {
        show(block = false)
        turnTo(true)
        compose.pass(80)
        val halfway = shadeAt(180, 2)
        assertNotEquals(Color.White, halfway)
        assertNotEquals(jade, halfway)
        assertEquals(halfway, shadeAt(2, 777))
        compose.pass(300)
        assertEquals(jade, shadeAt(180, 2))
        turnTo(false)
        compose.pass(48)
        assertNotEquals(jade, shadeAt(180, 2))
        compose.pass(200)
        assertEquals(Color.White, shadeAt(180, 2))
    }

    @Test
    fun hangingUpWhileItGrowsFoldsFromWhereItIsAndCallingAgainGrowsFromThere() {
        show()
        turnTo(true)
        compose.pass(200)
        assertEquals(jade, shadeAt(180, 440))
        turnTo(false)
        assertEquals(jade, shadeAt(180, 440))
        compose.pass(64)
        turnTo(true)
        compose.pass(500)
        assertEquals(jade, shadeAt(180, 2))
        compose.onNodeWithText("Listening").assertIsDisplayed()
    }

    @Test
    fun withAnimationsOffTheCallPageIsThereAtOnceAndGoneAtOnce() {
        show(still = true)
        turnTo(true)
        assertEquals(jade, shadeAt(180, 2))
        turnTo(false)
        assertEquals(Color.White, shadeAt(180, 2))
        assertEquals(Color.White, shadeAt(180, 440))
    }
}
