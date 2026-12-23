package app.otto.ui

import android.content.pm.PackageManager
import android.webkit.RenderProcessGoneDetail
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import app.otto.car3d.Car3dStage
import app.otto.garage.SavedCar
import app.otto.garage.model3d.CarPaint
import app.otto.garage.model3d.CarSpot
import app.otto.garage.model3d.readyCars
import app.otto.garage.partHistory
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.garage.MaintenanceLog
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.storage.CarPhoto
import app.otto.theme.OttoTheme
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CarStageTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val taps = mutableListOf<String>()

    private fun in3d(paint: CarPaint? = CarPaint.Silver, photoInstead: Boolean = false, due: Set<CarSpot> = emptySet(), car: SavedCar = car("Moose")) = CarIn3d(
        readyCars.first(),
        paint,
        photoInstead,
        due,
        historyOf = { car.partHistory(it.part, Clock.System.now()) },
        onPaint = { taps += "paint: $it" },
        onPhotoInstead = { taps += "photo instead: $it" },
    )

    private fun page() = compose.activity.webViews().single()

    private fun fromThePage(say: Car3dStage.OttoCar.() -> Unit) {
        page().says(say)
        compose.waitForIdle()
    }

    private fun waitForThePhoto() = compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Photo of Moose").fetchSemanticsNodes().isNotEmpty() }

    private fun ready() = fromThePage { ready() }

    private fun show(photo: CarPhoto? = null, in3d: CarIn3d? = null) = compose.setContent {
        OttoTheme { CarStage("Moose", photo, actions, in3d, Units.UsCustomary) }
    }

    private val actions = CarPhotoActions(onChosen = {}, onRemove = { taps += "remove" }, onNoPhotoApp = {}, onCameraRefused = {})

    @Test
    fun withNoPictureOneCanBeChosenAndTakenOnlyWithACamera() {
        show()
        compose.onNodeWithText("Add photo").performClick()
        compose.onNodeWithText("Gallery").assertExists()
        compose.onNodeWithText("Camera").assertDoesNotExist()
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun aPhoneWithACameraCanTakeTheCarsPhoto() {
        shadowOf(RuntimeEnvironment.getApplication().packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        show()
        compose.onNodeWithText("Add photo").performClick()
        compose.onNodeWithText("Camera").assertExists()
    }

    @Test
    fun aPictureFillsTheStageAndCanBeRemoved() {
        show(carPhoto())
        compose.onNodeWithText("Add photo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Change photo").performClick()
        compose.onNodeWithText("Remove").performClick()
        assertEquals(listOf("remove"), taps)
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun thePhotoNeverShowsWhileA3dCarLoads() {
        show(carPhoto(), in3d())
        compose.onNodeWithContentDescription("Photo of Moose").assertDoesNotExist()
        ready()
        compose.onNodeWithContentDescription("Photo of Moose").assertDoesNotExist()
        compose.onNodeWithContentDescription("3D model of Moose").assertExists()
    }

    @Test
    fun aCarWithNoPhotoAsksForOneOnThePhotoSide() {
        show(photo = null, in3d(photoInstead = true))
        assertEquals(emptyList(), compose.activity.webViews())
        compose.onNodeWithText("Add photo").performClick()
        compose.onNodeWithText("Gallery").assertExists()
        compose.onNodeWithText("Photo").assertIsSelected()
    }

    @Test
    fun aCarWithNo3dModelHasNoSwitch() {
        show(carPhoto())
        compose.onNodeWithText("3D model").assertDoesNotExist()
        compose.onNodeWithText("Photo").assertDoesNotExist()
    }

    @Test
    fun theCameraButtonOnlyPicksAPhotoWhileThe3dModelShows() {
        show(carPhoto(), in3d())
        compose.onNodeWithContentDescription("Change photo").performClick()
        compose.onNodeWithText("Gallery").assertExists()
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun removingThePhotoGoesBackToThe3dModel() {
        show(carPhoto(), in3d(photoInstead = true))
        compose.onNodeWithContentDescription("Change photo").performClick()
        compose.onNodeWithText("Remove").performClick()
        assertEquals(listOf("photo instead: false", "remove"), taps)
    }

    @Test
    fun theColorKeyPicksThePaint() {
        show(photo = null, in3d(paint = null))
        compose.onNodeWithContentDescription("Color").performClick()
        compose.onNodeWithContentDescription("Dark blue").performClick()
        assertEquals(listOf("paint: DarkBlue"), taps)
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithContentDescription("Dark blue").assertDoesNotExist()
    }

    @Test
    fun aPickedPaintColorsTheCarWithoutLoadingItAgain() {
        var shown by mutableStateOf(in3d(CarPaint.White))
        compose.setContent { OttoTheme { CarStage("Moose", null, actions, shown, Units.UsCustomary) } }
        ready()
        val first = page()
        shown = in3d(CarPaint.Orange)
        compose.waitForIdle()
        assertSame(first, page())
        assertEquals("window.paint('${CarPaint.Orange.hex}')", page().lastScript())
        shown = in3d(paint = null)
        compose.waitForIdle()
        assertEquals("window.paint('${CarPaint.UntilPicked.hex}')", page().lastScript())
    }

    @Test
    fun thePhotoHasNoPaintToChange() {
        show(carPhoto(), in3d(photoInstead = true))
        compose.onNodeWithContentDescription("Color").assertDoesNotExist()
    }

    @Test
    fun thePhotoCanTakeThePlaceOfThe3dCarAndBack() {
        var shown by mutableStateOf(in3d())
        compose.setContent { OttoTheme { CarStage("Moose", carPhoto(), actions, shown, Units.UsCustomary) } }
        ready()
        compose.onNodeWithText("3D model").assertIsSelected().performClick()
        compose.onNodeWithText("Photo").performClick()
        shown = in3d(photoInstead = true)
        compose.waitForIdle()
        assertEquals(emptyList(), compose.activity.webViews())
        waitForThePhoto()
        compose.onNodeWithText("3D model").performClick()
        assertEquals(listOf("photo instead: true", "photo instead: false"), taps)
    }

    @Test
    fun aDragTurnsAndTiltsTheCarWithoutScrollingHome() {
        val home = LazyListState()
        compose.setContent {
            OttoTheme {
                LazyColumn(state = home) {
                    item { CarStage("Moose", null, actions, in3d(), Units.UsCustomary) }
                    item { Spacer(Modifier.height(3_000.dp)) }
                }
            }
        }
        ready()
        val car = compose.onNodeWithContentDescription("3D model of Moose")
        car.performTouchInput { swipeUp() }
        compose.waitForIdle()
        val (across, down) = checkNotNull(Regex("""window\.turn\((.+),(.+)\)""").matchEntire(page().lastScript().orEmpty())).destructured
        assertEquals(0f, across.toFloat())
        assertTrue(down.toFloat() < 0, down)
        assertEquals(0, home.firstVisibleItemScrollOffset)
        car.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertTrue(page().lastScript().orEmpty().startsWith("window.turn(-"), page().lastScript())
    }

    @Test
    fun twoFingersZoomTheCar() {
        show(photo = null, in3d())
        ready()
        compose.onNodeWithContentDescription("3D model of Moose").performTouchInput {
            pinch(start0 = center - Offset(40f, 0f), end0 = center - Offset(120f, 0f), start1 = center + Offset(40f, 0f), end1 = center + Offset(120f, 0f))
        }
        compose.waitForIdle()
        val by = checkNotNull(Regex("""window\.zoom\((.+)\)""").matchEntire(page().lastScript().orEmpty())).groupValues[1].toFloat()
        assertTrue(by > 1, "$by")
    }

    @Test
    fun aTapIsPassedToTheCar() {
        show(photo = null, in3d())
        ready()
        compose.onNodeWithContentDescription("3D model of Moose").performTouchInput { click(Offset(30.dp.toPx(), 50.dp.toPx())) }
        compose.waitForIdle()
        assertEquals("window.tap(30.0,50.0)", page().lastScript())
    }

    @Test
    fun aTappedTireOpensWhatIsDueAndTheNewestWork() {
        val work = listOf("Four new tires" to 2021, "Tire patch" to 2020, "Older tire patch" to 2019)
        val log = work.map { (name, year) -> ServiceEntry(checkNotNull(ServiceWork.Described.of(name)), DoneWhen.On(LocalDate(year, 6, 2)), Miles(52_000), EntrySource.App) }
        show(photo = null, in3d(car = car("Moose").copy(maintenance = MaintenanceLog(log))))
        ready()
        fromThePage { tapped("rear-right") }
        compose.onNodeWithText("Rear right tire").assertExists()
        compose.onNodeWithText("Four new tires").assertExists()
        compose.onNodeWithText("Tire patch").assertExists()
        compose.onNodeWithText("Older tire patch").assertDoesNotExist()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Rear right tire").assertDoesNotExist()
        assertEquals("window.leave()", page().lastScript())
    }

    @Test
    fun aPartWithNothingLoggedSaysSo() {
        show(photo = null, in3d())
        ready()
        fromThePage { tapped("windshield") }
        compose.onNodeWithText("No record yet").assertExists()
    }

    @Test
    fun aScreenReaderCanOpenAPart() {
        show(photo = null, in3d())
        ready()
        val parts = compose.onNodeWithContentDescription("3D model of Moose").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnUiThread { parts.single { it.label == "Front left tire" }.action() }
        assertEquals("window.choose('front-left')", page().lastScript())
    }

    @Test
    fun theDuePartsAreMarkedOnTheCar() {
        show(carPhoto(), in3d(due = setOf(CarSpot.FrontLeft)))
        ready()
        assertEquals("window.markDue([\"${CarSpot.FrontLeft.id}\"])", page().lastScript())
    }

    @Test
    fun aViewerThatFailsShowsThePhotoAndCanBeLoadedAgain() {
        show(carPhoto(), in3d())
        fromThePage { failed("no WebGL") }
        assertEquals(emptyList(), compose.activity.webViews())
        waitForThePhoto()
        compose.onNodeWithText("Reload").performClick()
        compose.waitForIdle()
        ready()
        compose.onNodeWithContentDescription("3D model of Moose").assertExists()
    }

    @Test
    fun aRenderProcessThatDiesShowsTheOutlineInsteadOfCrashing() {
        show(photo = null, in3d())
        ready()
        val dead = page()
        compose.runOnUiThread { assertTrue(shadowOf(dead).webViewClient.onRenderProcessGone(dead, crashed)) }
        compose.waitForIdle()
        assertEquals(emptyList(), compose.activity.webViews())
        assertTrue(shadowOf(dead).wasDestroyCalled())
        compose.onNodeWithText("Reload").assertExists()
    }

    @Suppress("DEPRECATION")
    private val crashed = object : RenderProcessGoneDetail() {
        override fun didCrash(): Boolean = true

        override fun rendererPriorityAtExit(): Int = 0
    }

    @Test
    fun without3dNothingOffersIt() {
        show(carPhoto())
        compose.onNodeWithText("3D", substring = true).assertDoesNotExist()
    }
}
