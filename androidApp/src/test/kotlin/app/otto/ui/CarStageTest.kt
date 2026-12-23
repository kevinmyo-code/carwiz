package app.otto.ui

import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import app.otto.garage.model3d.CAR_BIN
import app.otto.garage.model3d.CAR_JSON
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.Car3dState
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.CarSpot
import app.otto.storage.CarPhoto
import app.otto.theme.OttoTheme
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertTrue
import okio.Path.Companion.toPath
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

    private fun in3d(state: Car3dState, build: CarBuildProgress? = null, due: Set<CarSpot> = emptySet()) = CarIn3d(state, build, due, onOpen = { taps += "3d" })

    private fun page() = compose.activity.webViews().single()

    private fun ready() {
        page().says { ready() }
        compose.waitForIdle()
    }

    private fun aModel() = Car3dState.Shown(Car3dModel(CAR_JSON.toPath(), CAR_BIN.toPath(), setOf(CarSpot.FrontLeft)))

    private fun show(photo: CarPhoto? = null, in3d: CarIn3d? = null) = compose.setContent {
        OttoTheme { CarStage("Corolla", photo, CarPhotoActions(onChosen = {}, onRemove = { taps += "remove" }, onNoPhotoApp = {}, onCameraRefused = {}), in3d) }
    }

    @Test
    fun withNoPictureOneCanBeChosenAndTakenOnlyWithACamera() {
        show()
        compose.onNodeWithText("Add a photo").performClick()
        compose.onNodeWithText("Choose a photo").assertExists()
        compose.onNodeWithText("Take a photo").assertDoesNotExist()
        compose.onNodeWithText("Remove photo").assertDoesNotExist()
    }

    @Test
    fun aPhoneWithACameraCanTakeTheCarsPhoto() {
        shadowOf(RuntimeEnvironment.getApplication().packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        show()
        compose.onNodeWithText("Add a photo").performClick()
        compose.onNodeWithText("Take a photo").assertExists()
    }

    @Test
    fun aPictureFillsTheStageAndCanBeRemoved() {
        show(carPhoto())
        compose.onNodeWithText("Add a photo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Change photo").performClick()
        compose.onNodeWithText("Remove photo").performClick()
        assertEquals(listOf("remove"), taps)
        compose.onNodeWithText("Remove photo").assertDoesNotExist()
    }

    @Test
    fun the3dCarIsOfferedUnderThePictureOnlyWhereItIsOpen() {
        show(carPhoto(), in3d(Car3dState.Empty(damaged = false)))
        compose.onNodeWithText("Turn it into a 3D car").performClick()
        assertEquals(listOf("3d"), taps)
    }

    @Test
    fun aBuildSaysHowFarItIsInsteadOfOfferingAnother() {
        show(carPhoto(), in3d(Car3dState.Empty(damaged = false), CarBuildProgress.Building))
        compose.onNodeWithText("Turn it into a 3D car").assertDoesNotExist()
        compose.onNodeWithText("Building your 3D car").performClick()
        assertEquals(listOf("3d"), taps)
    }

    @Test
    fun the3dCarCoversThePhotoOnceItIsReady() {
        show(carPhoto(), in3d(aModel()))
        compose.onNodeWithContentDescription("3D car of Corolla").assertDoesNotExist()
        compose.onNodeWithText("Turn it into a 3D car").assertDoesNotExist()
        ready()
        compose.onNodeWithContentDescription("3D car of Corolla").performClick()
        assertEquals(listOf("3d"), taps)
    }

    @Test
    fun aSidewaysDragTurnsTheCarAndOpensNothing() {
        show(photo = null, in3d(aModel()))
        ready()
        compose.onNodeWithContentDescription("3D car of Corolla").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertTrue(page().lastScript().orEmpty().startsWith("window.turn(-"), page().lastScript())
        assertEquals(emptyList(), taps)
    }

    @Test
    fun theDuePartsAreMarkedOnTheCar() {
        show(carPhoto(), in3d(aModel(), due = setOf(CarSpot.FrontLeft)))
        ready()
        assertEquals("window.markDue([\"${CarSpot.FrontLeft.id}\"])", page().lastScript())
    }

    @Test
    fun aViewerThatFailsLeavesThePhoto() {
        show(carPhoto(), in3d(aModel()))
        page().says { failed("no WebGL") }
        compose.waitForIdle()
        assertEquals(emptyList(), compose.activity.webViews())
        compose.onNodeWithContentDescription("3D car of Corolla").assertDoesNotExist()
        compose.onNodeWithContentDescription("Change photo").assertExists()
    }

    @Test
    fun aViewerThatFailsStillLeadsToThe3dCar() {
        show(photo = null, in3d(aModel()))
        page().says { failed("the graphics context was lost") }
        compose.waitForIdle()
        compose.onNodeWithText("Open the 3D car").performClick()
        assertEquals(listOf("3d"), taps)
    }

    @Test
    fun aRebuiltCarTakesThePlaceOfTheOldOne() {
        var shown by mutableStateOf(in3d(aModel()))
        compose.setContent { OttoTheme { CarStage("Corolla", null, CarPhotoActions({}, {}, {}, {}), shown) } }
        ready()
        val old = page()
        shown = in3d(aModel())
        compose.waitForIdle()
        assertNotSame(old, page())
        ready()
        compose.onNodeWithContentDescription("3D car of Corolla").assertExists()
    }

    @Test
    fun without3dNothingOffersIt() {
        show(carPhoto())
        compose.onNodeWithText("3D", substring = true).assertDoesNotExist()
    }
}
