package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-mdpi")
class FoundDetailsMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val looking = car("Corolla").copy(vin = corollaVin)
    private val decoded = looking.copy(decode = VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), warnings = emptySet()))
    private var shown by mutableStateOf(looking)

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(still: Boolean = false) {
        compose.setContent {
            OttoTheme {
                CompositionLocalProvider(LocalReducedMotion provides still) {
                    Box(Modifier.fillMaxSize().background(OttoTheme.colors.page)) {
                        CarDetailsSection(shown, photo = null, CarPhotoActions(onChosen = {}, onRemove = {}, onNoPhotoApp = {}, onCameraRefused = {}), Units.UsCustomary, onRename = {}, onTypeVin = {}, onEditDetails = {})
                    }
                }
            }
        }
        compose.frames(2)
    }

    private fun inkOf(text: String): Int {
        val at = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot
        val image = compose.activity.screen("found-details")
        val card = OttoColors.Light.card.toArgb()
        return (at.top.roundToInt() until at.bottom.roundToInt()).sumOf { y ->
            (at.left.roundToInt() until at.right.roundToInt()).count { x -> image.getPixel(x, y).let { it != card && android.graphics.Color.red(it) < 90 } }
        }
    }

    @Test
    fun detailsFoundWhileTheScreenIsOpenArriveOneAfterAnother() {
        show()
        compose.pass(500)
        compose.change { shown = decoded }
        compose.onNodeWithText("Gasoline").assertExists()
        assertEquals(0, inkOf("TOYOTA"))
        compose.pass(240)
        assertNotEquals(0, inkOf("TOYOTA"))
        assertEquals(0, inkOf("Gasoline"))
        compose.pass(500)
        assertNotEquals(0, inkOf("Gasoline"))
    }

    @Test
    fun detailsKnownWhenTheScreenOpensAreThereAtOnce() {
        shown = decoded
        show()
        val ink = inkOf("Gasoline")
        assertNotEquals(0, ink)
        compose.pass(600)
        assertEquals(ink, inkOf("Gasoline"))
    }

    @Test
    fun theLookupLineBreathesWhileTheLookupRuns() {
        show()
        val bright = pixels()
        compose.pass(900)
        assertNotEquals(bright, pixels())
    }

    @Test
    fun withAnimationsOffTheLineHoldsStillAndTheDetailsAreThereAtOnce() {
        show(still = true)
        val bright = pixels()
        compose.pass(900)
        assertEquals(bright, pixels())
        compose.change { shown = decoded }
        assertNotEquals(0, inkOf("Gasoline"))
    }

    private fun pixels(): List<Int> = compose.activity.screen("found-details").run { IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }.asList() }
}
