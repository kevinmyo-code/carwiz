package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.otto.garage.AdapterLamp
import app.otto.garage.LinkState
import app.otto.model.Units
import app.otto.theme.OttoTheme
import app.otto.voice.HomeWarmUp
import app.otto.voice.PastCalls
import app.otto.voice.Preconnect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeShownTest {
    @get:Rule
    val compose = createComposeRule()

    private var preconnects = 0
    private val warmUp = HomeWarmUp(
        {
            preconnects++
            Preconnect.Warmed
        },
        CoroutineScope(Dispatchers.Unconfined),
        TestTimeSource(),
    ) {}

    @Test
    fun openingHomeWarmsTheSpeechConnectionOnceAndRedrawingHomeDoesNotWarmItAgain() {
        var callLive by mutableStateOf(false)
        var shown = 0
        compose.setContent {
            OttoTheme { Home(callLive) { shown++ } }
        }
        compose.waitForIdle()
        callLive = true
        compose.waitForIdle()
        assertEquals(1, shown)
    }

    @Test
    fun rotatingHomeRebuildsItButMakesNoSecondWarmUp() {
        val restoration = StateRestorationTester(compose)
        var shown = 0
        restoration.setContent {
            OttoTheme {
                Home(callLive = false) {
                    shown++
                    warmUp.homeShown()
                }
            }
        }
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(2, shown)
        assertEquals(1, preconnects)
    }

    @Composable
    private fun Home(callLive: Boolean, onShown: () -> Unit) = HomeScreen(
        cars = emptyList(),
        car = HomeCar.Own(car("Daily driver", reads())),
        units = Units.UsCustomary,
        callLive = callLive,
        look = HomeLook(dark = false, onToggleDark = {}),
        picks = CarPicks(onPick = {}, onAnotherCar = {}, onGarage = {}),
        adapter = AdapterLamp.NoAdapter,
        onAdapter = {},
        onCall = {},
        onSettings = {},
        onOpenCar = {},
        onShown = onShown,
    )
}
