package app.otto.ui

import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.car3d.Car3dSite
import app.otto.car3d.Car3dStage
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.garage.model3d.BuildFailure
import app.otto.garage.model3d.BuildRefusal
import app.otto.garage.model3d.BuildStop
import app.otto.garage.model3d.CAR_BIN
import app.otto.garage.model3d.CAR_JSON
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.Car3dState
import app.otto.garage.model3d.Car3dTrouble
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.CarSpot
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import okio.Path.Companion.toPath
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class Car3dScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val oldRotation = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate(2020, 5, 1)), Miles(41_000), EntrySource.App)
    private val newTires = ServiceEntry(checkNotNull(ServiceWork.Described.of("Four new tires")), DoneWhen.On(LocalDate(2021, 6, 2)), Miles(52_000), EntrySource.App)
    private val gti = car("GTI").copy(maintenance = MaintenanceLog(listOf(oldRotation, newTires)))
    private var shownCar by mutableStateOf(gti)
    private var state by mutableStateOf<Car3dState>(Car3dState.Loading)
    private var chosen = 0
    private var photographed = 0
    private var built = 0
    private var build by mutableStateOf<CarBuildProgress?>(null)

    private fun show(car: SavedCar, shown: Car3dState) {
        shownCar = car
        state = shown
        compose.setContent { OttoTheme { Car3dScreen(shownCar, state, build, Units.UsCustomary, onChoose = { chosen++ }, onPhotograph = { photographed++ }, onBuild = { built++ }, onBack = {}) } }
    }

    private fun showModel(car: SavedCar = gti, trouble: Car3dTrouble? = null) =
        show(car, Car3dState.Shown(Car3dModel(CAR_JSON.toPath(), CAR_BIN.toPath(), setOf(CarSpot.FrontLeft, CarSpot.RearRight, CarSpot.Hood, CarSpot.Windshield)), trouble))

    private fun page(): WebView = compose.activity.webViews().single()

    private fun fromThePage(say: Car3dStage.OttoCar.() -> Unit) {
        page().says(say)
        compose.waitForIdle()
    }

    private fun lastScript(): String? = page().lastScript()

    @Test
    fun aCarWithNoModelOffersToChooseAFile() {
        show(gti, Car3dState.Empty(trouble = null))
        compose.onNodeWithText("This car has no 3D model yet.").assertExists()
        compose.onNodeWithText("Choose a 3D car file").performClick()
        assertEquals(1, chosen)
        compose.onNodeWithText("Photograph your car").performClick()
        assertEquals(1, photographed)
    }

    @Test
    fun aBuildSaysHowFarItIsAndOffersNothingElse() {
        build = CarBuildProgress.Sending(sent = 12, of = 84)
        show(gti, Car3dState.Empty(trouble = null))
        compose.onNodeWithText("12 of 84 sent. Keep Otto open.").assertExists()
        compose.onNodeWithText("Photograph your car").assertDoesNotExist()
        build = CarBuildProgress.Building
        compose.onNodeWithText("This takes about half an hour. You can close Otto and come back.").assertExists()
    }

    @Test
    fun aBuildThatLostItsConnectionTriesAgain() {
        build = CarBuildProgress.Stopped(BuildStop.Refused(BuildRefusal.NoAnswer))
        show(gti, Car3dState.Empty(trouble = null))
        compose.onNodeWithText("Otto couldn't reach the server. Check your connection and try again.").assertExists()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, built)
    }

    @Test
    fun badPhotosAskForANewWalk() {
        build = CarBuildProgress.Stopped(BuildStop.Failed(BuildFailure.NoCarFound))
        show(gti, Car3dState.Empty(trouble = null))
        compose.onNodeWithText("Otto didn't find the car. Walk again with the whole car in each photo.").assertExists()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.onNodeWithText("Photograph your car").performClick()
        assertEquals(1, photographed)
    }

    @Test
    fun aCarWithAModelCanStillBePhotographed() {
        showModel()
        compose.onNodeWithText("Photos").performClick()
        assertEquals(1, photographed)
    }

    @Test
    fun aRefusedFileSaysWhy() {
        show(gti, Car3dState.Empty(Car3dTrouble.NotA3dCar))
        compose.onNodeWithText("That file is not a 3D car.").assertExists()
        compose.onNodeWithText("Choose a 3D car file").assertExists()
    }

    @Test
    fun aRefusedReplacementSaysWhyBesideTheOldModel() {
        showModel(trouble = Car3dTrouble.Damaged)
        compose.onNodeWithText("That 3D car file is damaged. Get a new copy and try again.").assertExists()
        assertEquals(Car3dSite.START, shadowOf(page()).lastLoadedUrl)
    }

    @Test
    fun theModelLoadsThenAsksForATap() {
        showModel()
        assertEquals(Car3dSite.START, shadowOf(page()).lastLoadedUrl)
        compose.onNodeWithText("Loading the 3D car").assertIsDisplayed()
        fromThePage { ready() }
        compose.onNodeWithText("Loading the 3D car").assertDoesNotExist()
        compose.onNodeWithText("Tap a tire or the hood.").assertIsDisplayed()
    }

    @Test
    fun aTappedTireShowsWhatIsDueAndWhatWasDone() {
        showModel()
        fromThePage { ready() }
        fromThePage { tapped("rear-right") }
        compose.onNodeWithText("Rear right tire").assertIsDisplayed()
        compose.onNodeWithText("Overdue").assertExists()
        compose.onNodeWithText("No record yet").assertExists()
        compose.onNodeWithText("Four new tires").assertExists()
        compose.onNodeWithText("52,000 mi").assertExists()
        compose.onNodeWithText("Jun 2, 2021").assertExists()
        fromThePage { tapped("") }
        compose.onNodeWithText("Tap a tire or the hood.").assertIsDisplayed()
    }

    @Test
    fun aPartWithNothingLoggedSaysSo() {
        showModel(car("GTI"))
        fromThePage { ready() }
        fromThePage { tapped("windshield") }
        compose.onNodeWithText("Windshield").assertIsDisplayed()
        compose.onNodeWithText("No record yet").assertExists()
    }

    @Test
    fun duePartsAreMarkedOnceThePageIsReadyAndAgainWhenTheLogbookChanges() {
        showModel()
        assertEquals(null, lastScript())
        fromThePage { ready() }
        assertEquals("""window.markDue(["front-left","rear-right"])""", lastScript())
        shownCar = car("GTI")
        compose.waitForIdle()
        assertEquals("window.markDue([])", lastScript())
    }

    @Test
    fun theFourButtonsTurnTheCar() {
        showModel()
        fromThePage { ready() }
        for ((name, side) in listOf("Front" to "front", "Driver" to "driver", "Back" to "back", "Passenger" to "passenger")) {
            compose.onNodeWithText(name).performClick()
            assertEquals("window.look('$side')", lastScript())
        }
    }

    @Test
    fun aPageThatFailsSaysSoAndTryAgainOpensANewOne() {
        showModel()
        val failed = page()
        fromThePage { failed("This browser cannot show 3D.") }
        compose.onNodeWithText("Couldn't show the 3D car.").assertIsDisplayed()
        compose.onNodeWithText("This browser cannot show 3D.").assertIsDisplayed()
        assertTrue(shadowOf(failed).wasDestroyCalled())
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertNotSame(failed, page())
        compose.onNodeWithText("Loading the 3D car").assertIsDisplayed()
    }

    @Test
    fun aRenderProcessThatDiesShowsTheFailureInsteadOfCrashing() {
        showModel()
        fromThePage { ready() }
        val dead = page()
        compose.runOnUiThread { assertTrue(shadowOf(dead).webViewClient.onRenderProcessGone(dead, crashed)) }
        compose.onNodeWithText("Couldn't show the 3D car.").assertIsDisplayed()
        assertEquals(emptyList(), compose.activity.webViews())
        assertTrue(shadowOf(dead).wasDestroyCalled())
    }

    @Test
    fun replaceFileChoosesAnother() {
        showModel()
        compose.onNodeWithText("Replace file").performClick()
        assertEquals(1, chosen)
    }

    @Suppress("DEPRECATION")
    private val crashed = object : RenderProcessGoneDetail() {
        override fun didCrash(): Boolean = true

        override fun rendererPriorityAtExit(): Int = 0
    }
}
