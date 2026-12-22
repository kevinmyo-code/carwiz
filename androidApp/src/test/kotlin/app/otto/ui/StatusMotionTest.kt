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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TROUBLE = "1 active code"
private const val CLEAR = "All clear"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-mdpi")
class StatusMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val colors = OttoColors.Light
    private val sick = car("Cherokee", reads(stored = codes("P0171")))
    private val well = car("Cherokee", reads())
    private var shown by mutableStateOf<SavedCar>(sick)

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Column(Modifier.fillMaxSize().background(OttoTheme.colors.page)) { HomeCarBlocks(HomeCar.Own(shown), ScanState.Idle, Units.UsCustomary, callLive = false, noCheckActions, onGo = {}) }
                }
            }
        }
        compose.frames(2)
    }

    private fun become(next: SavedCar) = compose.change { shown = next }

    private fun image() = compose.activity.screen("status")

    private fun fill(): Color = Color(image().getPixel(340, 50))

    private fun checkColumns(): List<Int> = image().run { (22..54).filter { x -> (18..52).any { y -> Color(getPixel(x, y)).red < 0.3f } } }

    @Test
    fun theFillDrainsWhileTheNewWordIsAlreadyThereForAScreenReader() {
        show()
        assertEquals(colors.alert, fill())
        become(well)
        compose.onNodeWithText(CLEAR).assertExists()
        compose.onNodeWithText(TROUBLE).assertDoesNotExist()
        compose.pass(250)
        assertTrue(fill() != colors.alert && fill() != colors.card, "the fill is ${fill()}")
        compose.pass(500)
        assertEquals(colors.card, fill())
    }

    @Test
    fun theCheckDrawsItselfFromLeftToRight() {
        show()
        become(well)
        compose.pass(310)
        val part = checkColumns()
        compose.pass(500)
        val whole = checkColumns()
        assertTrue(part.isNotEmpty() && part.last() < whole.last() - 4, "$part then $whole")
        assertEquals(whole.first(), part.first())
    }

    @Test
    fun aCarThatIsClearWhenHomeOpensDoesNotMove() {
        shown = well
        show()
        val check = checkColumns()
        assertEquals(colors.card, fill())
        compose.pass(800)
        assertEquals(check, checkColumns())
    }

    @Test
    fun choosingAnotherCarShowsItsStateAtOnce() {
        show()
        become(car("GTI", reads()))
        assertEquals(colors.card, fill())
    }

    @Test
    fun aCodeThatComesBackHalfwayTurnsTheBlockBack() {
        show()
        become(well)
        compose.pass(250)
        become(sick)
        assertNotEquals(colors.card, fill())
        compose.pass(800)
        assertEquals(colors.alert, fill())
        compose.onNode(hasText(TROUBLE) and isHeading()).assertExists()
    }

    @Test
    fun withAnimationsOffTheBlockChangesAtOnce() {
        show(still = true)
        become(well)
        assertEquals(colors.card, fill())
        val check = checkColumns()
        compose.pass(800)
        assertEquals(check, checkColumns())
    }
}
