package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.otto.backend.Account
import app.otto.backend.AccountState
import app.otto.backend.SignInProvider
import app.otto.garage.AdapterLamp
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.model.Units
import app.otto.settings.Appearance
import app.otto.sync.SyncState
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
import app.otto.voice.RateAsk
import app.otto.voice.RateQuestion
import app.otto.voice.Remembered
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.check.CarCheck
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
    private fun Home(dark: Boolean, shown: HomeCar = HomeCar.Own(corolla), callLive: Boolean = false, asked: RateQuestion? = null) = HomeScreen(
        cars = listOf(corolla, car("Daily driver")),
        car = shown,
        units = Units.UsCustomary,
        callLive = callLive,
        picks = CarPicks(onPick = {}, onAnotherCar = {}, onAddCar = {}),
        adapter = AdapterLamp.Connected,
        scan = ScanState.Idle,
        checkActions = noCheckActions,
        rateAsk = asked?.let { RateAsk(callAt, it) },
        onRate = { _, _ -> },
        onBuildOfferClosed = {},
        onCall = {},
        onGo = {},
        onShown = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Settings(account: AccountView = AccountView(AccountState.SignedOut)) = SettingsScreen(
        Appearance.Light,
        onChoose = {},
        helpImprove = false,
        onHelpImprove = {},
        recallAlerts = true,
        onRecallAlerts = {},
        carAlerts = true,
        onCarAlerts = {},
        remembers = true,
        onRemembers = {},
        onOpenMemory = {},
        pastCalls = PastCalls.Kept(listOf(pastCall())),
        onPastCalls = {},
        account = account,
        accountActions = noAccountActions,
        deleteData = DeleteData.Closed,
        deleteDataActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
        deleteUploads = DeleteUploads.Closed,
        deleteUploadsActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
        onReportIssue = {},
        onNotices = {},
        onTrialCode = { false },
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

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
        synced = false,
        onOpen = {},
        onDeleteAll = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    @Composable
    private fun Transcript() = TranscriptScreen(
        call = pastCall(),
        callLive = false,
        synced = false,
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
        synced = false,
        carNames = mapOf(CarId("Mum's Corolla") to "Mum's Corolla"),
        byHand = MemoryByHand(UserName.Known("Sam"), {}, { _, _, _ -> }, { _, _ -> }, {}),
        failed = false,
        onForget = {},
        onForgetEverything = {},
        onBack = {},
        modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
    )

    private val corollaWithHistory = car("Mum's Corolla", reads(stored = codes("P0420")), reads(stored = codes("P0420"), pending = codes("P0171"), engineLight = true))
        .copy(vin = corollaVin)
        .drivenTo(84_210)

    @Composable
    private fun Car(shown: SavedCar = corollaWithHistory) = CarDashboard(
        car = shown,
        picked = true,
        openIssues = emptyList(),
        photo = null,
        photoActions = CarPhotoActions({}, {}, {}, {}),
        units = Units.UsCustomary,
        scan = ScanState.Idle,
        scanActions = ScanActions({}, {}, {}, {}, {}),
        callLive = false,
        onBack = {},
        onSwitch = {},
        onRename = {},
        vinActions = noVinTyped,
        sheetActions = noSheetGiven,
        onMaintenance = {},
        onCall = {},
        onAsk = {},
        onRepairAnswer = { _, _ -> },
        onLiveData = {},
        onCodes = {},
        onHealthHistory = {},
        onShareScan = {},
        onDriveHistory = {},
        onGuides = {},
        onCheck = {},
        onEditDetails = {},
        onOpenCode = {},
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

    private fun homeAnotherCar(dark: Boolean) = shot("home-another-car-${look(dark)}", dark) { Home(dark, HomeCar.Another(CarCheck.Asking())) }.apply {
        assertShowsNot(palette(dark).alert)
        assertShows(palette(dark).call)
    }

    private fun homeNoCar(dark: Boolean) = shot("home-no-car-${look(dark)}", dark) { Home(dark, HomeCar.None) }.apply {
        assertShows(palette(dark).call)
    }

    private fun settingsSignedIn(sync: SyncState, name: String, dark: Boolean) =
        shot("settings-$name-${look(dark)}", dark) { Settings(AccountView(AccountState.SignedIn(Account(SignInProvider.Google, "Kevin")), sync = sync)) }.apply {
            assertCorner(palette(dark).page)
            assertShows(palette(dark).card)
            assertShows(palette(dark).sunk)
        }

    private fun homeRateCall(dark: Boolean) = shot("home-rate-call-${look(dark)}", dark) { Home(dark, asked = RateQuestion.HowItWent) }.apply {
        assertShows(palette(dark).sunk)
        assertShows(palette(dark).call)
    }

    private fun homeRateCallWhy(dark: Boolean) = shot("home-rate-call-why-${look(dark)}", dark) { Home(dark, asked = RateQuestion.WhatWentWrong) }.apply {
        assertShows(palette(dark).sunk)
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

    @Test fun homeAskingHowTheCallWentInLight() { homeRateCall(dark = false) }

    @Test fun homeAskingHowTheCallWentInDark() { homeRateCall(dark = true) }

    @Test fun homeAskingWhatWentWrongInLight() { homeRateCallWhy(dark = false) }

    @Test fun homeAskingWhatWentWrongInDark() { homeRateCallWhy(dark = true) }

    @Test
    fun homeReturningToALiveCallInLight() {
        shot("home-live-call-light", dark = false) { Home(dark = false, callLive = true) }.assertShows(OttoColors.Light.call)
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

    @Test fun settingsInStepInLight() { settingsSignedIn(SyncState.InStep, "in-step", dark = false) }

    @Test fun settingsInStepInDark() { settingsSignedIn(SyncState.InStep, "in-step", dark = true) }

    @Test fun settingsWithAnotherAccountsCarsInLight() { settingsSignedIn(SyncState.AnotherAccount, "another-account", dark = false) }

    @Test fun settingsWithAnotherAccountsCarsInDark() { settingsSignedIn(SyncState.AnotherAccount, "another-account", dark = true) }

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

}
