package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import app.otto.garage.CarId
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanState
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.PastCalls
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class ClusterScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(dark: Boolean, screen: @Composable () -> Unit) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
        }
    }

    @Composable
    private fun Home() = HomeScreen(
        car = car("Mum's Corolla", reads(stored = codes("P0420"), engineLight = true)),
        link = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX")),
        callLive = false,
        onCall = {},
        onGarage = {},
        onSettings = {},
        onOpenCar = {},
        pastCalls = PastCalls.Kept(listOf(pastCall())),
        onPastCalls = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun HomeWithToast() = Box(Modifier.fillMaxSize()) {
        Home()
        Toast("Call saved to Past calls", onGone = {}, Modifier.align(Alignment.BottomCenter))
    }

    @Composable
    private fun PastCalls() = PastCallsScreen(
        calls = PastCalls.Kept(
            listOf(
                pastCall(),
                pastCall(car = "Daily driver", question = "There is a squeal from the front when I brake hard at low speed, mostly in the morning.", started = Instant.parse("2026-12-10T17:30:00Z")),
            ),
        ),
        onOpen = {},
        onDeleteAll = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Transcript() = TranscriptScreen(
        call = pastCall(),
        callLive = false,
        onCall = {},
        onDelete = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Garage() = GarageScreen(
        garage = Garage(
            cars = listOf(
                car("Daily driver", reads()),
                car("Mum's Corolla", reads(stored = codes("P0420"), engineLight = true)).copy(vin = corollaVin),
            ),
            selected = CarId("Mum's Corolla"),
        ),
        link = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX")),
        scan = ScanState.Idle,
        scanActions = ScanActions({}, {}, {}, {}, {}),
        onOpen = {},
        onDelete = {},
        onAdd = {},
        onShareLog = {},
        onDisconnect = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Car() = CarDashboard(
        car = car("Mum's Corolla", reads(stored = codes("P0420")), reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true))
            .copy(vin = corollaVin),
        scan = ScanState.Idle,
        scanActions = ScanActions({}, {}, {}, {}, {}),
        callLive = false,
        onBack = {},
        onSwitch = {},
        onRename = {},
        onCall = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Garage() = GarageScreen(
        garage = Garage(
            cars = listOf(
                car("Daily driver", reads()),
                car("Mum's Corolla", reads(stored = codes("P0420"), engineLight = true)).copy(vin = corollaVin),
            ),
            selected = CarId("Mum's Corolla"),
        ),
        link = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX")),
        scan = ScanState.Idle,
        scanActions = ScanActions({}, {}, {}, {}, {}),
        onOpen = {},
        onDelete = {},
        onAdd = {},
        onShareLog = {},
        onDisconnect = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Car() = CarDashboard(
        car = car("Mum's Corolla", reads(stored = codes("P0420")), reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true))
            .copy(vin = corollaVin),
        scan = ScanState.Idle,
        scanActions = ScanActions({}, {}, {}, {}, {}),
        callLive = false,
        onBack = {},
        onSwitch = {},
        onRename = {},
        onCall = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Call() = CallScreen(
        state = CallScreenState(
            CallState.Speaking,
            listOf(TranscriptLine(Who.Otto, "Otto here."), TranscriptLine(Who.User, "The engine light came on."), TranscriptLine(Who.Otto, "I see P0420. That is the catalyst.")),
            AudioMode.Speaker,
            length = { 84.seconds },
        ),
        onType = {},
        onSwitch = {},
        onHangUp = {},
        carName = "Mum's Corolla",
        callTime = { "1:24" },
        photoButton = { PhotoButton(onCamera = {}, onGallery = {}) },
        modifier = Modifier.fillMaxSize(),
    )

    @Test
    fun homeInDark() {
        show(dark = true) { Home() }
        compose.activity.screen("home-dark").assertCorner(OttoColors.Dark.page)
    }

    @Test
    fun homeInLight() {
        show(dark = false) { Home() }
        compose.activity.screen("home-light").assertCorner(OttoColors.Light.page)
    }

    @Test
    fun garageInDark() {
        show(dark = true) { Garage() }
        compose.activity.screen("garage-dark").apply {
            assertCorner(OttoColors.Dark.page)
            assertShows(OttoColors.Dark.fault)
        }
    }

    @Test
    fun garageInLight() {
        show(dark = false) { Garage() }
        compose.activity.screen("garage-light").apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.fault)
        }
    }

    @Test
    fun carInDark() {
        show(dark = true) { Car() }
        compose.activity.screen("car-dark").apply {
            assertShows(OttoColors.Dark.fault)
            assertShows(OttoColors.Dark.call)
        }
    }

    @Test
    fun carInLight() {
        show(dark = false) { Car() }
        compose.activity.screen("car-light").apply {
            assertShows(OttoColors.Light.fault)
            assertShows(OttoColors.Light.call)
        }
    }

    @Test
    fun callInDark() {
        show(dark = true) { Call() }
        compose.activity.screen("call-dark").assertCorner(OttoColors.Dark.callPage)
    }

    @Test
    fun callInLight() {
        show(dark = false) { Call() }
        compose.activity.screen("call-light").assertCorner(OttoColors.Light.callPage)
    }

    @Test
    fun homeWithTheSavedToastInDark() {
        show(dark = true) { HomeWithToast() }
        compose.activity.screen("home-toast-dark").apply {
            assertCorner(OttoColors.Dark.page)
            assertShows(OttoColors.Dark.ink)
        }
    }

    @Test
    fun homeWithTheSavedToastInLight() {
        show(dark = false) { HomeWithToast() }
        compose.activity.screen("home-toast-light").apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.ink)
        }
    }

    @Test
    fun pastCallsInDark() {
        show(dark = true) { PastCalls() }
        compose.activity.screen("past-calls-dark").assertCorner(OttoColors.Dark.page)
    }

    @Test
    fun pastCallsInLight() {
        show(dark = false) { PastCalls() }
        compose.activity.screen("past-calls-light").assertCorner(OttoColors.Light.page)
    }

    @Test
    fun transcriptInDark() {
        show(dark = true) { Transcript() }
        compose.activity.screen("transcript-dark").apply {
            assertShows(OttoColors.Dark.call)
            assertCorner(OttoColors.Dark.page)
        }
    }

    @Test
    fun transcriptInLight() {
        show(dark = false) { Transcript() }
        compose.activity.screen("transcript-light").apply {
            assertShows(OttoColors.Light.call)
            assertCorner(OttoColors.Light.page)
        }
    }
}
