package app.otto.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import app.otto.garage.Scan
import app.otto.garage.ScanState
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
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

    private fun offer(couldBe: List<SavedCar>) = ScanState.NewCar(Scan(Instant.fromEpochSeconds(0), reads()), couldBe, visit = 1)

    private fun show(couldBe: List<SavedCar>, justCheck: (() -> Unit)? = { justChecked++ }) = show(offer(couldBe), justCheck)

    private fun show(offer: ScanState.NewCar, justCheck: (() -> Unit)? = { justChecked++ }) = compose.setContent {
        OttoTheme(dark = false) { NewCarSheet(offer, onClaim = { claimed += it }, onAdd = { added += it }, onJustCheck = justCheck, onDismiss = {}) }
    }

    @Test
    fun aNameTypedForOneNewCarIsNotGivenToTheNext() {
        var offer by mutableStateOf(offer(emptyList()))
        compose.setContent { OttoTheme(dark = false) { NewCarSheet(offer, onClaim = {}, onAdd = { added += it }, onJustCheck = null, onDismiss = {}) } }
        compose.onNode(hasSetTextAction() and hasText("Name (optional)")).performTextInput("Mum's Corolla")
        offer = offer.copy(visit = 2)
        compose.onNodeWithText("Add").performClick()
        assertEquals(listOf(""), added)
    }

    @Test
    fun whileACallIsLiveNotMineIsNotOffered() {
        show(couldBe = listOf(car("Toyota Corolla")), justCheck = null)
        compose.onNodeWithText("Other car, don't save").assertDoesNotExist()
        compose.onNodeWithText("My Toyota Corolla").assertExists()
    }

    @Test
    fun withNoCarItCouldBeTheNewCarIsAddedUnderTheNameTyped() {
        show(couldBe = emptyList())
        compose.onNode(hasSetTextAction() and hasText("Name (optional)")).performTextInput("Mum's Corolla ")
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
    fun aNewVinOffersToAddACarFirstAndKeepsTheCarWithoutAVinAsAChoice() {
        show(couldBe = listOf(car("Toyota Corolla")))
        val claim = compose.onNodeWithText("My Toyota Corolla")
        assertTrue(claim.fill() != ink)
        assertEquals(ink, compose.onNodeWithText("New car").fill())
        claim.performClick()
        assertEquals(listOf(CarId("Toyota Corolla")), claimed)
    }

    @Test
    fun twoCarsWithoutAVinAreBothListedAboveAddingANewCarWhichIsTheMainChoice() {
        show(couldBe = listOf(car("Toyota Corolla"), car("New car")))
        val corolla = compose.onNodeWithText("My Toyota Corolla")
        val other = compose.onNodeWithText("My New car")
        assertTrue(listOf(corolla, other).none { it.fill() == ink })
        assertTrue(other.top() < compose.onNodeWithText("New car").top())
        assertEquals(ink, compose.onNodeWithText("New car").fill())
        other.performClick()
        assertEquals(listOf(CarId("New car")), claimed)
    }

    @Test
    fun notMineJustChecksTheCarAndNeitherAddsNorClaimsIt() {
        show(couldBe = listOf(car("Toyota Corolla")))
        compose.onNodeWithText("Other car, don't save").performScrollTo().performClick()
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

    private val readTruck = CarDetails("Ford", "F-150", 2016, engine = null, fuel = null)

    @Test
    fun aCarThatDoesNotMatchThePickedOneIsNamedAndTheCarItFitsIsTheMainChoice() {
        val truck = car("Truck")
        val moose = car("Moose")
        show(offer(listOf(truck, moose)).copy(read = readTruck, likely = truck, clashes = moose))
        compose.onNodeWithText("The VIN says 2016 Ford F-150. That doesn't match Moose. Pick the right car or add a new one.").assertExists()
        assertEquals(ink, compose.onNodeWithText("My Truck").fill())
        assertTrue(compose.onNodeWithText("My Moose").fill() != ink)
    }

    @Test
    fun whenOnlyTheCarThatDoesNotMatchIsLeftAddingIsTheMainChoice() {
        val moose = car("Moose")
        show(offer(listOf(moose)).copy(read = readTruck, clashes = moose))
        compose.onNodeWithText("My Moose").assertExists()
        assertEquals(ink, compose.onNodeWithText("Add").fill())
    }

    @Test
    fun aVinOneCharacterOffTheTypedOneOffersToFixIt() {
        show(couldBe = listOf(car("Corolla").copy(vin = Vin.parse("2T1BURHE0JC000007"))))
        compose.onNodeWithText("VIN 2T1BURHE0JC000001 is one character off the VIN you typed for Corolla. If this is that car, pick it to fix the VIN.").assertExists()
        compose.onNodeWithText("My Corolla").performClick()
        assertEquals(listOf(CarId("Corolla")), claimed)
    }

    @Test
    fun aCarThatIsNotSavedSaysOttoCanAskAgain() {
        show(couldBe = emptyList())
        compose.onNodeWithText("Otto keeps nothing about it, so it can ask again after a restart.").assertExists()
    }
}
