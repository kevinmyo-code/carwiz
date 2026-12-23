package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import app.otto.garage.AdapterLamp
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.Units
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.CardDeck
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAME = 32L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-mdpi")
class MotionShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sick = car("Cherokee", reads(stored = codes("P0171")))
    private val well = car("Cherokee", reads())
    private var shown by mutableStateOf(sick)
    private var onCall by mutableStateOf(false)
    private var state by mutableStateOf(CallState.Listening)
    private var route by mutableStateOf<Route>(Route.Home)

    @Before
    fun pauseTheClock() {
        compose.mainClock.autoAdvance = false
    }

    private fun show(screen: @Composable () -> Unit) {
        compose.setContent {
            OttoTheme(false) { Box(Modifier.fillMaxSize().background(OttoTheme.colors.page)) { screen() } }
        }
        compose.pass(500)
    }

    private fun film(name: String, count: Int) = repeat(count) { frame ->
        compose.activity.screen("motion-$name-${frame.toString().padStart(2, '0')}")
        compose.pass(FRAME)
    }

    @Composable
    private fun Home(shown: SavedCar) = HomeScreen(
        cars = listOf(shown),
        car = HomeCar.Own(shown),
        units = Units.UsCustomary,
        callLive = false,
        picks = CarPicks(onPick = {}, onAnotherCar = {}, onAddCar = {}),
        adapter = AdapterLamp.Connected,
        scan = ScanState.Idle,
        checkActions = noCheckActions,
        rateAsk = null,
        onRate = { _, _ -> },
        onBuildOfferClosed = {},
        onCall = { onCall = true },
        onGo = {},
        onShown = {},
        modifier = Modifier.fillMaxSize(),
    )

    @Composable
    private fun Call() = CallScreen(
        state = CallScreenState(state, listOf(TranscriptLine(Who.Otto, "Otto here.")), AudioMode.Speaker, length = { 84.seconds }, deck = CardDeck.Empty),
        onType = {},
        onSwitch = {},
        onHangUp = {},
        carName = "Cherokee",
        callTime = { "1:24" },
        modifier = Modifier.fillMaxSize(),
    )

    @Test
    fun theCallOpensAndFolds() {
        show { CallStage(onCall, app = { Home(sick) }, call = { _, _ -> Call() }) }
        compose.onNode(hasText("Call Otto", substring = true)).performClick()
        film("call-opens", 14)
        compose.change { onCall = false }
        film("call-folds", 12)
    }

    @Test
    fun aPageOpensAndGoesBack() {
        show { KeepsPlace(route, Modifier.fillMaxSize()) { shown, _ -> if (shown == Route.Home) Home(sick) else NoticesScreen(onBack = {}) } }
        compose.change { route = Route.Notices }
        film("page-opens", 10)
        compose.change { route = Route.Home }
        film("page-goes-back", 10)
    }

    @Test
    fun theDialTurnsWhileOttoThinks() {
        show { Call() }
        compose.change { state = CallState.Thinking }
        film("thinking", 64)
        compose.pass(400)
        compose.change { state = CallState.Speaking }
        film("talking", 12)
    }

    @Test
    fun theEngineLightClears() {
        show { Home(shown) }
        compose.change { shown = well }
        film("clears", 24)
    }
}
