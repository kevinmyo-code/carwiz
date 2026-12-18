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
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.SelectedCar
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.settings.Appearance
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallNote
import app.otto.voice.CallState
import app.otto.voice.DistillState
import app.otto.voice.IssueState
import app.otto.voice.MemoryId
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.PastCalls
import app.otto.voice.PastCallsNotice
import app.otto.voice.Remembered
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
class ThemedScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(dark: Boolean, screen: @Composable () -> Unit) = compose.setContent {
        OttoTheme(dark) {
            CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
        }
    }

    private val callAt = Instant.parse("2026-12-12T09:00:00Z")

    private val corolla = car("Mum's Corolla", reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true)).copy(vin = corollaVin).drivenTo(84_210)

    @Composable
    private fun Home(dark: Boolean, shown: HomeCar = HomeCar.Own(corolla), callLive: Boolean = false) = HomeScreen(
        cars = listOf(corolla, car("Daily driver")),
        car = shown,
        units = Units.UsCustomary,
        callLive = callLive,
        look = HomeLook(dark, onToggleDark = {}),
        picks = CarPicks(onPick = {}, onAnotherCar = {}, onGarage = {}),
        onCall = {},
        onSettings = {},
        onOpenCar = {},
        onShown = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Settings() = SettingsScreen(
        Appearance.Light,
        onChoose = {},
        helpImprove = false,
        onHelpImprove = {},
        remembers = true,
        onRemembers = {},
        onOpenMemory = {},
        pastCalls = PastCalls.Kept(listOf(pastCall())),
        onPastCalls = {},
        deleteData = DeleteData.Closed,
        deleteDataActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
        deleteUploads = DeleteUploads.Closed,
        deleteUploadsActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun FirstRun() = FirstRunScreen(onCall = {}, onChat = {}, onGarage = {}, onSettings = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))

    @Composable
    private fun HomeWithToast(dark: Boolean) = Box(Modifier.fillMaxSize()) {
        Home(dark)
        Toast("Call saved to Past calls", key = 0, shownFor = PastCallsNotice.Saved.shownFor, onGone = {}, Modifier.align(Alignment.BottomCenter))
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
    private fun Memory() = MemoryScreen(
        shelf = MemoryShelf.Kept(
            MemoryStore(
                memories = listOf(
                    Remembered.AboutUser(MemoryId("u1"), "Drives the highway to work", callAt, setOf(callAt)),
                    Remembered.OpenIssue(MemoryId("i1"), "Shakes above 60 mph", callAt, setOf(callAt), CarId("Mum's Corolla"), IssueState.Open),
                ),
                notes = listOf(CallNote(callAt, CarId("Mum's Corolla"), "Asked about the engine light after a fill-up")),
                ledger = mapOf(callAt to DistillState.Done),
            ),
        ),
        remembers = true,
        carNames = mapOf(CarId("Mum's Corolla") to "Mum's Corolla"),
        failed = false,
        onForget = {},
        onForgetEverything = {},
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
            selected = SelectedCar.Own(CarId("Mum's Corolla")),
        ),
        link = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX")),
        held = NearbyAdapter("00:11", "OBDLink CX"),
        scan = ScanState.Idle,
        scanActions = ScanActions({}, {}, {}, {}, {}),
        callLive = false,
        onSelect = {},
        onOpen = {},
        onAnotherCar = {},
        onDelete = {},
        onAdd = {},
        onShareLog = {},
        onDisconnect = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    private val corollaWithHistory = car("Mum's Corolla", reads(stored = codes("P0420")), reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true))
        .copy(vin = corollaVin)
        .drivenTo(84_210)

    @Composable
    private fun Car(shown: SavedCar = corollaWithHistory) = CarDashboard(
        car = shown,
        units = Units.UsCustomary,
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

    private fun shot(name: String, dark: Boolean, screen: @Composable () -> Unit): android.graphics.Bitmap {
        show(dark) { screen() }
        return compose.activity.screen(name)
    }

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun homeInTrouble(dark: Boolean) = shot("home-trouble-${look(dark)}", dark) { Home(dark) }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).alert)
        assertShows(palette(dark).call)
    }

    private fun homeClear(dark: Boolean) = shot("home-clear-${look(dark)}", dark) { Home(dark, HomeCar.Own(car("Daily driver", reads()).drivenTo(12_480))) }.apply {
        assertCorner(palette(dark).page)
        assertShowsNot(palette(dark).alert)
        assertShows(palette(dark).card)
    }

    private fun homeNotScanned(dark: Boolean) = shot("home-not-scanned-${look(dark)}", dark) { Home(dark, HomeCar.Own(car("Weekend truck"))) }.apply {
        assertShowsNot(palette(dark).alert)
        assertShows(palette(dark).call)
    }

    private fun homeAnotherCar(dark: Boolean) = shot("home-another-car-${look(dark)}", dark) { Home(dark, HomeCar.Another) }.apply {
        assertShowsNot(palette(dark).alert)
        assertShows(palette(dark).call)
    }

    private fun homeNoCar(dark: Boolean) = shot("home-no-car-${look(dark)}", dark) { Home(dark, HomeCar.None) }.apply {
        assertShows(palette(dark).call)
    }

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    @Test fun homeInTroubleInLight() { homeInTrouble(dark = false) }

    @Test fun homeInTroubleInDark() { homeInTrouble(dark = true) }

    @Test fun homeClearInLight() { homeClear(dark = false) }

    @Test fun homeClearInDark() { homeClear(dark = true) }

    @Test fun homeNotScannedInLight() { homeNotScanned(dark = false) }

    @Test fun homeNotScannedInDark() { homeNotScanned(dark = true) }

    @Test fun homeWithAnotherCarInLight() { homeAnotherCar(dark = false) }

    @Test fun homeWithAnotherCarInDark() { homeAnotherCar(dark = true) }

    @Test fun homeWithNoCarInLight() { homeNoCar(dark = false) }

    @Test fun homeWithNoCarInDark() { homeNoCar(dark = true) }

    @Test
    fun homeReturningToALiveCallInLight() {
        shot("home-live-call-light", dark = false) { Home(dark = false, callLive = true) }.assertShows(OttoColors.Light.call)
    }

    @Test
    fun garageInDark() {
        shot("garage-dark", dark = true) { Garage() }.apply {
            assertCorner(OttoColors.Dark.page)
            assertShows(OttoColors.Dark.fault)
        }
    }

    @Test
    fun garageInLight() {
        shot("garage-light", dark = false) { Garage() }.apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.fault)
            assertShows(OttoColors.Light.card)
        }
    }

    @Test
    fun carInTroubleInDark() {
        shot("car-dark", dark = true) { Car() }.apply {
            assertShows(OttoColors.Dark.alert)
            assertShows(OttoColors.Dark.call)
        }
    }

    @Test
    fun carInTroubleInLight() {
        shot("car-light", dark = false) { Car() }.apply {
            assertShows(OttoColors.Light.alert)
            assertShows(OttoColors.Light.call)
        }
    }

    @Test
    fun carClearInDark() {
        shot("car-clear-dark", dark = true) { Car(car("Daily driver", reads()).drivenTo(12_480)) }.apply {
            assertShowsNot(OttoColors.Dark.alert)
            assertShows(OttoColors.Dark.card)
        }
    }

    @Test
    fun carClearInLight() {
        shot("car-clear-light", dark = false) { Car(car("Daily driver", reads()).drivenTo(12_480)) }.apply {
            assertShowsNot(OttoColors.Light.alert)
            assertShows(OttoColors.Light.card)
        }
    }

    @Test
    fun callInDark() {
        shot("call-dark", dark = true) { Call() }.apply {
            assertCorner(OttoColors.Dark.callPage)
            assertShows(OttoColors.Dark.callKey)
            assertShows(OttoColors.Dark.hangUp)
        }
    }

    @Test
    fun callInLight() {
        shot("call-light", dark = false) { Call() }.apply {
            assertCorner(OttoColors.Light.callPage)
            assertShows(OttoColors.Light.callKey)
            assertShows(OttoColors.Light.hangUp)
        }
    }

    @Test
    fun homeWithTheSavedToastInDark() {
        shot("home-toast-dark", dark = true) { HomeWithToast(dark = true) }.apply {
            assertCorner(OttoColors.Dark.page)
            assertShows(OttoColors.Dark.ink)
        }
    }

    @Test
    fun homeWithTheSavedToastInLight() {
        shot("home-toast-light", dark = false) { HomeWithToast(dark = false) }.apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.ink)
        }
    }

    @Test
    fun pastCallsInDark() {
        shot("past-calls-dark", dark = true) { PastCalls() }.assertCorner(OttoColors.Dark.page)
    }

    @Test
    fun pastCallsInLight() {
        shot("past-calls-light", dark = false) { PastCalls() }.apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.card)
        }
    }

    @Test
    fun transcriptInDark() {
        shot("transcript-dark", dark = true) { Transcript() }.apply {
            assertShows(OttoColors.Dark.call)
            assertCorner(OttoColors.Dark.page)
        }
    }

    @Test
    fun transcriptInLight() {
        shot("transcript-light", dark = false) { Transcript() }.apply {
            assertShows(OttoColors.Light.call)
            assertShows(OttoColors.Light.sunk)
        }
    }

    @Test
    fun settingsInLight() {
        shot("settings-light", dark = false) { Settings() }.apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.card)
        }
    }

    @Test
    fun settingsInDark() {
        shot("settings-dark", dark = true) { Settings() }.assertShows(OttoColors.Dark.card)
    }

    @Test
    fun memoryInLight() {
        shot("memory-light", dark = false) { Memory() }.apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.card)
        }
    }

    @Test
    fun memoryInDark() {
        shot("memory-dark", dark = true) { Memory() }.assertShows(OttoColors.Dark.card)
    }

    @Test
    fun firstRunInLight() {
        shot("first-run-light", dark = false) { FirstRun() }.apply {
            assertCorner(OttoColors.Light.page)
            assertShows(OttoColors.Light.call)
        }
    }
}
