package app.otto

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.storage.forgetSharedPaths
import app.otto.ui.CallViewModel
import app.otto.voice.AudioMode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = KnowledgeTestApplication::class, qualifiers = "w360dp-h780dp")
class OpenedDuringACallTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val truck = CarId("truck")

    private val recallTap = Intent(app, MainActivity::class.java)
        .putExtra("kind", "recall").putExtra("make", "Ford").putExtra("model", "F-150").putExtra("model_year", "2017")
    private val carLink = Intent(Intent.ACTION_VIEW, Uri.parse("otto-car://car/${"a".repeat(22)}/${"b".repeat(43)}"))

    @BeforeTest
    fun readTheSharedPathsOfThisTest() = forgetSharedPaths()

    @AfterTest
    fun endTheCall() = app.graph.currentCall.close()

    private fun launch(intent: Intent = Intent(app, MainActivity::class.java)): ActivityController<MainActivity> {
        runBlocking { app.graph.garage.update { it.add(truck, "Truck").tell(truck, CarDetails("Ford", "F-150", 2017, null, Fuel.Gasoline)) } }
        return Robolectric.buildActivity(MainActivity::class.java, intent).setup().also {
            compose.waitUntil(WITHIN) { app.graph.garage.garage.value != null }
            compose.waitForIdle()
        }
    }

    private fun onACall(): ActivityController<MainActivity> = launch().also {
        compose.runOnUiThread { it.calls().start(AudioMode.ChatOnly) }
        compose.waitForIdle()
        compose.onNodeWithText(HANG_UP).assertExists()
    }

    private fun ActivityController<MainActivity>.calls() = ViewModelProvider(get())[CallViewModel::class.java]

    private fun ActivityController<MainActivity>.open(intent: Intent) {
        compose.runOnUiThread { newIntent(intent) }
        compose.waitForIdle()
    }

    private fun assertShownUnderTheCallBar(text: String) {
        compose.waitUntil(WITHIN) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(CALL_BAR).assertExists()
        compose.onNodeWithText(HANG_UP).assertDoesNotExist()
        assertTrue(app.graph.currentCall.onACall)
    }

    @Test
    fun aRecallTappedWhileTheCallIsBehindTheAppShowsAndTheCallStaysLive() {
        val activity = onACall()
        compose.runOnUiThread { activity.calls().hide() }
        compose.waitForIdle()
        activity.open(recallTap)
        assertShownUnderTheCallBar(RECALLS)
    }

    @Test
    fun aRecallTappedOverTheCallScreenShowsAndTheBarReturnsToTheCall() {
        val activity = onACall()
        activity.open(recallTap)
        assertShownUnderTheCallBar(RECALLS)
        compose.onNodeWithText(CALL_BAR).performClick()
        compose.onNodeWithText(HANG_UP).assertExists()
    }

    @Test
    fun aRecallThatOpensTheAppAnewDuringACallShows() {
        app.graph.currentCall.start(AudioMode.ChatOnly)
        launch(recallTap)
        assertShownUnderTheCallBar(RECALLS)
    }

    @Test
    fun aCarLinkOpenedOverTheCallScreenShowsTheCar() {
        val activity = onACall()
        activity.open(carLink)
        assertShownUnderTheCallBar(TAKE_CAR)
    }

    private companion object {
        const val WITHIN = 10_000L
        const val CALL_BAR = "On a call with Otto. Tap to return"
        const val HANG_UP = "Hang up"
        const val RECALLS = "2 recalls for this model"
        const val TAKE_CAR = "A car for your garage"
    }
}
