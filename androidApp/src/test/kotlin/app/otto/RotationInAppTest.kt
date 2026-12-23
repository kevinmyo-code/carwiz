package app.otto

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.otto.garage.CarForm
import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.storage.forgetSharedPaths
import app.otto.ui.GarageViewModel
import app.otto.voice.AudioMode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp")
class RotationInAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    @BeforeTest
    fun readTheSharedPathsOfThisTest() = forgetSharedPaths()

    @AfterTest
    fun endTheCall() = app.graph.currentCall.close()

    private fun launch(): ActivityController<MainActivity> =
        Robolectric.buildActivity(MainActivity::class.java).setup().also {
            compose.waitUntil(WITHIN) { app.graph.garage.garage.value != null }
            compose.waitForIdle()
        }

    private fun launchWithACar(): ActivityController<MainActivity> {
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        return launch()
    }

    private fun ActivityController<MainActivity>.rotate() {
        recreate()
        compose.waitForIdle()
    }

    @Test
    fun aRotationWhileCarAddedShowsKeepsThePageTheUserWentTo() {
        val activity = launchWithACar()
        val golf = CarForm("Golf", "", "Volkswagen", "Golf", "2016", "", Fuel.Gasoline, "")
        compose.runOnUiThread { ViewModelProvider(activity.get())[GarageViewModel::class.java].addByHand(golf, Units.UsCustomary) }
        compose.waitUntil(WITHIN) { compose.onAllNodesWithText("Car added").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("About Golf").assertExists()
        compose.onNodeWithContentDescription("Settings").performClick()
        activity.rotate()
        compose.onNodeWithText("Appearance").assertExists()
        compose.onNodeWithText("Car added").assertExists()
    }

    @Test
    fun theConsentSheetStaysThroughARotationAndAgreeingStartsTheCallThatWaited() {
        val activity = launch()
        compose.onNodeWithText("Chat with Otto").performClick()
        compose.onNodeWithText(CONSENT).assertExists()
        activity.rotate()
        compose.onNodeWithText(CONSENT).assertExists()
        assertEquals(null, app.graph.currentCall.call.value)
        compose.onNodeWithText("Agree and continue").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(CONSENT).assertDoesNotExist()
        assertEquals(AudioMode.ChatOnly, app.graph.currentCall.call.value?.mode?.value)
    }

    @Test
    fun notNowClosesTheConsentSheetForGood() {
        val activity = launchWithACar()
        compose.onNodeWithText("Call Otto").performClick()
        compose.onNodeWithText("Not now").performClick()
        activity.rotate()
        compose.onNodeWithText(CONSENT).assertDoesNotExist()
        assertEquals(null, app.graph.currentCall.call.value)
    }

    private companion object {
        const val WITHIN = 10_000L
        const val CONSENT = "Before you talk to Otto"
    }
}
