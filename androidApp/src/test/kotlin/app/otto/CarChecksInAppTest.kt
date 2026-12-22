package app.otto

import android.content.Intent
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKnowledge
import app.otto.ui.truckPack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

class KnowledgeTestApplication : TestOttoApplication() {
    override val vehicleKnowledge: VehicleKnowledge get() = VehicleKnowledge { KnowledgeLookup.Found(truckPack) }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = KnowledgeTestApplication::class, qualifiers = "w360dp-h780dp")
class CarChecksInAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val truck = CarId("truck")
    private val e90 = CarId("e90")

    private fun launch(intent: Intent = Intent(app, MainActivity::class.java)): ActivityController<MainActivity> {
        runBlocking {
            app.graph.garage.update {
                it.add(truck, "Truck").tell(truck, CarDetails("Ford", "F-150", 2017, null, Fuel.Gasoline))
                    .add(e90, "E90").tell(e90, CarDetails("BMW", "328i", 2009, Engine.Combustion(3.0, 6), Fuel.Gasoline))
            }
        }
        return Robolectric.buildActivity(MainActivity::class.java, intent).setup().also {
            compose.waitUntil(WITHIN) { app.graph.garage.garage.value != null }
            compose.waitForIdle()
        }
    }

    private fun waitFor(text: String) = compose.waitUntil(WITHIN) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(text: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun back() {
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
    }

    private val recallTap get() = Intent(app, MainActivity::class.java)
        .putExtra("kind", "recall").putExtra("make", "Ford").putExtra("model", "F-150").putExtra("model_year", "2017")

    private fun openCarPage() {
        compose.onNodeWithText("Codes").performClick()
        compose.waitForIdle()
    }

    @Test
    fun aTappedRecallNotificationOpensTheRecallsAndBackGoesToTheCar() {
        launch(recallTap)
        waitFor("2 recalls for this model")
        back()
        tap("Check this car")
    }

    @Test
    fun aRecallTappedWhileTheAppIsOpenOpensTheRecallsOfThatCar() {
        val activity = launch()
        compose.runOnUiThread { activity.newIntent(recallTap) }
        waitFor("2 recalls for this model")
        compose.onNodeWithText("2017 Ford F-150").assertExists()
    }

    @Test
    fun theCarPageOpensItsOwnTestsWhichSayThatNoAdapterIsConnected() {
        launch()
        openCarPage()
        tap("The car's own tests")
        waitFor("Read again")
        compose.onNodeWithText("Checks the car runs on itself as you drive.").assertExists()
        waitFor("The adapter is not connected.")
    }

    @Test
    fun aGuideOpenedFromALeakGoesBackToItsPlacesThenToTheFluids() {
        launch()
        openCarPage()
        tap("Find a fluid leak")
        tap("Engine oil")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Where to look on this car"))
        compose.onAllNodesWithText("Open the repair guide")[0].performScrollTo().performClick()
        compose.onNodeWithText("Where to look on this car").assertDoesNotExist()
        back()
        compose.onNodeWithText("Where to look on this car").assertExists()
        back()
        compose.onNodeWithText("What does the drip look like?").assertExists()
    }

    @Test
    fun editedDetailsAreSavedAndTheCarPageSaysSo() {
        launch()
        openCarPage()
        tap("Edit details")
        compose.onNode(hasSetTextAction() and hasText("Model")).performScrollTo().performTextReplacement("330i")
        compose.onNodeWithText("Save").performClick()
        waitFor("Details saved")
        assertEquals("330i", app.graph.garage.garage.value?.car(e90)?.details?.model)
        compose.onNodeWithText("Switch").assertExists()
    }

    private companion object {
        const val WITHIN = 10_000L
    }
}
