package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import app.otto.garage.AdapterPlace
import app.otto.garage.CallLive
import app.otto.garage.LiveBoard
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.SavedCar
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h1000dp-xhdpi")
class LiveDataScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val focused = mutableListOf<LivePid>()
    private var pauses = 0

    private fun show(board: LiveBoard, focus: LivePid? = null, paused: Boolean = false, dark: Boolean = false) = compose.setContent {
        OttoTheme(dark) {
            LiveDataScreen(
                board = board,
                focus = focus,
                paused = paused,
                onFocus = { focused += it },
                onPause = { pauses++ },
                onBack = {},
                modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
            )
        }
    }

    @Test
    fun theScreenSaysHowManyValuesItReadsAndFocusesEngineSpeed() {
        show(drive())
        compose.onNodeWithText("7 values from the car, every second").assertExists()
        compose.onNodeWithText("Engine speed").assertExists()
        compose.onNodeWithText("Low").assertExists()
        compose.onNodeWithText("5 min ago").assertExists()
    }

    @Test
    fun aScreenThatReadsAnotherCarNamesIt() {
        val accord = SavedCar(CarId("accord"), "Accord", vin = null, scans = emptyList())
        show(drive(AdapterPlace.GarageCar(accord)))
        compose.onNodeWithText("7 values from another car, Accord, every second").assertExists()
    }

    @Test
    fun aScreenThatReadsACarOutsideTheGarageSaysItIsAnotherCar() {
        show(drive(AdapterPlace.UnknownCar()))
        compose.onNodeWithText("7 values from another car, every second").assertExists()
    }

    @Test
    fun tappingATileFocusesItsValue() {
        show(drive())
        compose.onNodeWithText("Coolant").performClick()
        assertEquals(listOf(LivePid.CoolantTemperature), focused)
    }

    @Test
    fun tappingPauseAsksToFreezeTheScreen() {
        show(drive())
        compose.onNodeWithText("Pause").performClick()
        assertEquals(1, pauses)
    }

    @Test
    fun aPausedScreenOffersResume() {
        show(drive(), paused = true)
        compose.onNodeWithText("Resume").assertExists()
        compose.onNodeWithText("Paused").assertExists()
        compose.onNodeWithText("every second", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w412dp-h500dp-xhdpi")
    fun tappingAValueFurtherDownScrollsUpToTheBigGraph() {
        show(drive())
        compose.onNode(hasScrollAction()).performScrollToIndex(3)
        compose.onNodeWithText("Low").assertIsNotDisplayed()
        compose.onNodeWithText("Coolant").performClick()
        compose.onNodeWithText("Low").assertIsDisplayed()
    }

    @Test
    fun withNoAdapterTheScreenSaysSoAndHasNothingToPause() {
        show(LiveBoard.of(CallLive(LiveStatus.NoAdapter, emptyMap()), TestTimeSource().markNow(), Units.Metric))
        compose.onNodeWithText("No adapter connected.").assertExists()
        compose.onNodeWithText("Pause").assertDoesNotExist()
    }

    @Test
    fun theLightScreenDrawsItsTraceInInk() {
        show(drive())
        compose.activity.screen("live-data-light").apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.ink)
            assertShowsNot(OttoColors.Light.warning)
        }
    }

    @Test
    fun theDarkScreenDrawsItsTraceInInk() {
        show(drive(), dark = true)
        compose.activity.screen("live-data-dark").apply {
            assertCorner(OttoColors.Dark.page)
            assertShows(OttoColors.Dark.ink)
            assertShowsNot(OttoColors.Dark.warning)
        }
    }

    private fun drive(place: AdapterPlace = AdapterPlace.PickedCar): LiveBoard {
        val clock = TestTimeSource()
        val start = clock.markNow()
        val seconds = 0 until 5.minutes.inWholeSeconds.toInt()
        fun trace(value: (Int) -> Double) = seconds.map { LiveSample(start + it.seconds, Reading.Read(value(it))) }
        val samples = mapOf(
            LivePid.CoolantTemperature to trace { 88 + 3 * sin(it / 40.0) },
            LivePid.EngineSpeed to trace { 780 + 40 * sin(it / 3.0) + if (it in 120..200) 1600 * sin((it - 120) * PI / 80) else 0.0 },
            LivePid.LongTermFuelTrimBank1 to trace { 9 + sin(it / 25.0) },
            LivePid.ShortTermFuelTrimBank1 to trace { 2 + 3 * sin(it / 7.0) },
            LivePid.IntakeAirTemperature to trace { 34 + 2 * sin(it / 30.0) },
            LivePid.EngineLoad to trace { 22 + 8 * sin(it / 15.0) },
            LivePid.ControlModuleVoltage to trace { 14.1 + 0.1 * sin(it / 9.0) }.mapIndexed { index, sample -> if (index in 150..160) sample.copy(reading = Reading.NotRead.NoData) else sample },
        )
        return LiveBoard.of(CallLive(LiveStatus.Sampling(samples.keys), samples), start + 5.minutes, Units.Metric, place)
    }
}
