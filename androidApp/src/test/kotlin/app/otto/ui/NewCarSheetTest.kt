package app.otto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.otto.garage.SavedCar
import app.otto.model.CarId
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewCarSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val claimed = mutableListOf<CarId>()
    private val added = mutableListOf<String>()
    private var justChecked = 0

    private fun show(couldBe: List<SavedCar>, justCheck: (() -> Unit)? = { justChecked++ }) = compose.setContent {
        OttoTheme(dark = false) { NewCarSheet(corollaVin, couldBe, onClaim = { claimed += it }, onAdd = { added += it }, onJustCheck = justCheck, onDismiss = {}) }
    }

    @Test
    fun whileACallIsLiveNotMineIsNotOffered() {
        show(couldBe = listOf(car("Toyota Corolla")), justCheck = null)
        compose.onNodeWithText("Not mine, just check it").assertDoesNotExist()
        compose.onNodeWithText("This is my Toyota Corolla").assertExists()
    }

    @Test
    fun withNoCarItCouldBeTheNewCarIsAddedUnderTheNameTyped() {
        show(couldBe = emptyList())
        compose.onNode(hasSetTextAction() and hasText("Name, optional")).performTextInput("Mum's Corolla ")
        compose.onNodeWithText("Add").performClick()
        assertEquals(listOf("Mum's Corolla"), added)
    }

    @Test
    fun theNameCanStayEmpty() {
        show(couldBe = emptyList())
        compose.onNodeWithText("Add").performClick()
        assertEquals(listOf(""), added)
    }

    @Test
    fun theOneCarWithoutAVinIsTheMainChoiceAndAddingANewCarComesSecond() {
        show(couldBe = listOf(car("Toyota Corolla")))
        val claim = compose.onNodeWithText("This is my Toyota Corolla")
        assertEquals(ink, claim.fill())
        assertTrue(claim.top() < compose.onNodeWithText("Add a new car").top())
        claim.performClick()
        assertEquals(listOf(CarId("Toyota Corolla")), claimed)
    }

    @Test
    fun twoCarsWithoutAVinAreBothListedAboveAddingANewCarWithNeitherAsTheMainChoice() {
        show(couldBe = listOf(car("Toyota Corolla"), car("New car")))
        val corolla = compose.onNodeWithText("This is my Toyota Corolla")
        val other = compose.onNodeWithText("This is my New car")
        assertTrue(listOf(corolla, other).none { it.fill() == ink })
        assertTrue(other.top() < compose.onNodeWithText("Add a new car").top())
        other.performClick()
        assertEquals(listOf(CarId("New car")), claimed)
    }

    @Test
    fun notMineJustChecksTheCarAndNeitherAddsNorClaimsIt() {
        show(couldBe = listOf(car("Toyota Corolla")))
        compose.onNodeWithText("Not mine, just check it").performScrollTo().performClick()
        assertEquals(1, justChecked)
        assertEquals(emptyList(), added)
        assertEquals(emptyList(), claimed)
    }

    private val ink = OttoColors.Light.ink.toArgb()

    private fun SemanticsNodeInteraction.fill(): Int {
        val sheet = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
        val image = Bitmap.createBitmap(sheet.width, sheet.height, Bitmap.Config.ARGB_8888)
        sheet.draw(Canvas(image))
        val button = fetchSemanticsNode().boundsInWindow
        return image.getPixel(button.left.toInt() + EDGE_INSET_PX, button.center.y.toInt())
    }

    private fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().boundsInRoot.top

    private companion object {
        const val EDGE_INSET_PX = 6
    }
}
