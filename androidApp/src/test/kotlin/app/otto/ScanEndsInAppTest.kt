package app.otto

import android.os.Looper
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import app.otto.garage.ReadEnd
import app.otto.model.CarId
import app.otto.sims.SimRadio
import app.otto.storage.forgetSharedPaths
import app.otto.voice.AskedCarPage
import app.otto.voice.AskedCarScreen
import app.otto.voice.AskedPage
import app.otto.voice.AskedScreen
import app.otto.voice.ScreenAsk
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.toJavaDuration
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SimCarApplication::class, qualifiers = "w360dp-h780dp")
class ScanEndsInAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val corolla = CarId("corolla")

    @BeforeTest
    fun readTheSharedPathsOfThisTest() = forgetSharedPaths()

    @AfterTest
    fun letTheAdapterGo() = app.graph.carWatch.disconnect()

    private fun launchOn(page: AskedPage) {
        runBlocking { app.graph.garage.update { it.add(corolla, "Corolla") } }
        Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.waitUntil(WITHIN) { app.graph.garage.garage.value != null }
        compose.waitForIdle()
        compose.runOnUiThread { app.graph.screenDesk.ask(ScreenAsk.Open(page)) }
        compose.waitForIdle()
    }

    private fun aScanReadsTheCar() {
        val scan = MainScope().async { app.graph.carWatch.scanning.read(SimRadio.ADAPTER, corolla) }
        compose.waitUntil(WITHIN) {
            shadowOf(Looper.getMainLooper()).idleFor(STEP)
            scan.isCompleted
        }
        assertIs<ReadEnd.Unfiled>(runBlocking { scan.await() })
        val claim = MainScope().async { app.graph.carWatch.scanning.claim(corolla) }
        compose.waitUntil(WITHIN) {
            shadowOf(Looper.getMainLooper()).idleFor(STEP)
            claim.isCompleted
        }
        assertIs<ReadEnd.Filed>(runBlocking { claim.await() })
        compose.waitForIdle()
    }

    @Test
    fun theDetailsTheUserTypesStayWhenAScanEnds() {
        launchOn(AskedCarPage(corolla, AskedCarScreen.CarDetails))
        compose.onNode(hasSetTextAction() and hasText("Model")).performScrollTo().performTextReplacement("Corolla LE")
        aScanReadsTheCar()
        compose.onNodeWithText("Corolla LE").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Call Otto").assertExists()
    }

    @Test
    fun aScanWatchedOnTheAdapterPageEndsOnTheCar() {
        launchOn(AskedScreen.Adapter)
        compose.onNodeWithText("OBD adapter").assertExists()
        aScanReadsTheCar()
        compose.onNodeWithText("OBD adapter").assertDoesNotExist()
        compose.onNodeWithText("Call Otto").assertExists()
    }

    private companion object {
        const val WITHIN = 10_000L
        val STEP = 100.milliseconds.toJavaDuration()
    }
}
