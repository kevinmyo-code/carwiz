package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanState
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoTheme
import app.otto.voice.GuestOdometer
import app.otto.voice.GuestReason
import app.otto.voice.GuestVin
import app.otto.voice.MonitorTally
import app.otto.voice.SetupStop
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem
import app.otto.voice.check.CarCheck
import app.otto.voice.check.CheckStep
import app.otto.voice.check.ModelRecord
import app.otto.voice.check.VinEntry
import app.otto.voice.check.VinTrouble
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarCheckBlocksTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()
    private val opened = mutableListOf<String>()
    private val actions = CarCheckActions(
        onType = { taps += "type $it" },
        onReason = { taps += "reason $it" },
        onLookUp = { taps += "look up" },
        onLookUpAgain = { taps += "look up again" },
        onFixVin = { taps += "fix" },
        onKeepVin = { taps += "keep" },
        onReportsAgain = { taps += "reports again" },
        onStartOver = { taps += "start over" },
        onOpenCar = { taps += "open ${it.value}" },
        onOpenAdapter = { taps += "adapter" },
        read = ScanActions(onStart = { taps += "read" }, onPick = {}, onFix = { taps += "fix $it" }, onOpenAppSettings = {}, onDismiss = { taps += "dismiss" }),
    )
    private val otherCar = clearedRecently.copy(vin = GuestVin.LookedUp(dashVin, VinLookup.Decoded(soldAccord)))

    private fun show(check: CarCheck, scan: ScanState = ScanState.Idle, callLive: Boolean = false) = compose.setContent {
        val browser = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        CompositionLocalProvider(LocalUriHandler provides browser, LocalReducedMotion provides true) {
            OttoTheme { Column(Modifier.verticalScroll(rememberScrollState())) { CarCheckBlocks(check, scan, Units.UsCustomary, callLive, actions) } }
        }
    }

    private fun assertRow(name: String, value: String) = compose.onNode(hasText(name) and hasText(value)).assertExists()

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun assertShown(vararg texts: String) = texts.forEach { compose.onNodeWithText(it, substring = true).assertExists() }

    private fun assertNotShown(vararg texts: String) = texts.forEach { compose.onNodeWithText(it, substring = true).assertDoesNotExist() }

    @Test
    fun theStartAsksWhichCarItIsAndTakesAVinOrTheAdapter() {
        show(CarCheck.Asking())
        assertShown("Car check", "dashboard by the windshield", "driver's door sticker", "Nothing is saved")
        compose.onNodeWithText("Buying").assertIsSelected()
        compose.onNodeWithText("Look up VIN").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("1HG")
        tap("Helping")
        tap("Buying")
        tap("Read with adapter")
        assertEquals(listOf("type 1HG", "reason Friend", "read"), taps)
    }

    @Test
    fun badVinTextSaysWhatAVinIs() {
        show(CarCheck.Asking(entry = VinEntry("1HG", VinTrouble.NotAVin(3))))
        assertShown("17 letters and digits. No I, O, or Q.")
        tap("Look up VIN")
        assertEquals(listOf("look up"), taps)
    }

    @Test
    fun theVinOfAGarageCarOffersToOpenThatCar() {
        show(CarCheck.Asking(entry = VinEntry(adVin.value, VinTrouble.OwnCar(CarId("gti"), "GTI"))))
        assertShown("Your GTI, already in your garage.")
        assertNotShown("Look up VIN")
        tap("Open GTI")
        assertEquals(listOf("open gti"), taps)
    }

    @Test
    fun aVinAloneShowsWhatItSaysAndTheModelsRecallsWithoutClaimingTheyAreOpen() {
        show(checked())
        assertShown("6 recalls to check", "They cover some 2018 Accords.", "Sport", "CVT", "Front-wheel drive", "Marysville, Ohio", "569 complaints", "1,346 complaints", adVin.value)
        assertNotShown("Trouble codes", "All clear")
        tap("Read with adapter")
        tap("Check another car")
        assertEquals(listOf("read", "start over"), taps)
    }

    @Test
    fun aFoundCodeOpensItsRepairCostAndCauses() {
        show(checked(scan = clearedRecently.copy(codes = listOf(misfireCode), prePurchase = null)))
        assertNotShown("Usually $")
        tap("Repair cost and causes")
        assertShown("Usually $", "Common causes")
    }

    @Test
    fun aFailedLookupIsSaidUnderTheCodesToo() {
        val unread = GuestVin.LookedUp(adVin, VinLookup.Failed(VinLookupProblem.Unreachable))
        show(checked(given = null, scan = clearedRecently.copy(vin = unread, codes = listOf(misfireCode), prePurchase = null)))
        assertShown("VIN lookup failed")
        tap("Try again")
        assertEquals(listOf("look up again"), taps)
    }

    @Test
    fun theLinksOpenEachSiteWithNoVinInTheAddress() {
        show(checked())
        listOf("Recalls by VIN", "Theft and salvage", "Title history").forEach(::tap)
        assertEquals(listOf("https://www.nhtsa.gov/recalls", "https://www.nicb.org/vincheck", "https://www.vinaudit.com/"), opened)
        assertFalse(opened.any { adVin.value in it })
    }

    @Test
    fun aFriendsCarHasNothingAboutPaying() {
        show(checked(reason = GuestReason.Friend, scan = clearedRecently.copy(codes = listOf(misfireCode), prePurchase = null)))
        assertShown("1 trouble code", "P0301")
        assertNotShown("Before you pay", "before you pay", "Compare with the ad.")
    }

    @Test
    fun aRecentClearLeadsOverTheRecallsAndTheReadingsFollow() {
        show(checked(scan = clearedRecently))
        assertShown("Codes cleared 12\u00A0mi ago", "3 of 8 not finished", "84,209 mi", "Matches your entry", "Read again")
        assertNotShown("6 recalls to check")
    }

    @Test
    fun aCarWithNoSelfChecksIsNotSaidToHaveFinishedThem() {
        val none = clearedRecently.prePurchase?.copy(monitors = MonitorTally(incomplete = 0, supported = 0))
        show(checked(scan = clearedRecently.copy(prePurchase = none)))
        assertShown("None reported")
        assertNotShown("All finished", "0 of 0")
    }

    @Test
    fun aMismatchShowsBothVinsWholeAndOffersToFixTheTyping() {
        show(checked(scan = otherCar))
        assertShown("VINs don't match", "Compare both with the dashboard plate, the door sticker, and the title. Don't pay until they all agree.")
        compose.onNodeWithText(adVin.value, substring = true).assertExists()
        assertShown("Your entry")
        compose.onAllNodesWithText("From the car").assertCountEquals(2)
        tap("Edit VIN")
        assertEquals(listOf("fix"), taps)
    }

    @Test
    fun nothingFoundNeverSaysTheCarIsFine() {
        val noRecalls = accordRecord.copy(recalls = 0, complaints = emptyList())
        show(checked(record = noRecalls))
        assertShown("Nothing found so far", "Otto hasn't read the car itself yet")
    }

    @Test
    fun aReadWithNoCodesAndAFailedModelLookupIsNoAllClear() {
        val clean = clearedRecently.copy(prePurchase = null)
        show(checked(scan = clean, record = ModelRecord.Failed(accordRecord.vehicle)))
        assertShown("Nothing found so far", "This isn't an all-clear", "Couldn't look up recalls")
        tap("Try again")
        assertEquals(listOf("reports again"), taps)
    }

    @Test
    fun aFailedLookupCanBeTriedAgainAndAnUnknownVinFixed() {
        show(checked(given = GuestVin.LookedUp(adVin, VinLookup.Failed(VinLookupProblem.Unreachable)), record = ModelRecord.CarUnknown))
        assertShown("VIN lookup failed")
        tap("Try again")
        assertEquals(listOf("look up again"), taps)
    }

    @Test
    fun anUnknownVinSaysToCheckItAndCanBeFixed() {
        show(checked(given = GuestVin.LookedUp(adVin, VinLookup.UnknownVin), record = ModelRecord.CarUnknown))
        assertShown("VIN not recognized", "Check each character")
        tap("Edit VIN")
        assertEquals(listOf("fix"), taps)
    }

    @Test
    fun aReadUsesTheSetupWordsWhileItRunsAndWhenItStops() {
        show(checked(step = CheckStep.Reading), scan = ScanState.ReadingCar(NearbyAdapter("00:11", "OBDLink CX"), target = null))
        assertShown("Reading the car with OBDLink CX.")
        assertNotShown("Read with adapter")
    }

    @Test
    fun noAdapterSaysWhatToDoAndTriesAgain() {
        show(CarCheck.Asking(step = CheckStep.ReadStopped(SetupStop.NoAdapterFound)))
        assertShown("No adapter found.")
        tap("Try again")
        tap("Close")
        assertEquals(listOf("read", "dismiss"), taps)
    }

    @Test
    fun anAdapterLastInTheUsersCarAsksWhereItIsNow() {
        show(CarCheck.Asking(step = CheckStep.LastInOwnCar("Truck")))
        assertShown("Adapter last used in your Truck", "Is it in the car you're checking now?")
        tap("Yes, read")
        tap("No")
        assertEquals(listOf("read", "dismiss"), taps)
    }

    @Test
    fun anAdapterWithAnOddNameIsPickedOnTheAdapterPage() {
        show(CarCheck.Asking(step = CheckStep.ReadStopped(SetupStop.NoneNamedLikeAnAdapter)))
        tap("Pick adapter")
        assertEquals(listOf("adapter"), taps)
    }

    @Test
    fun duringACallTheCheckOnlyShowsAndPointsToOtto() {
        show(checked(), callLive = true)
        assertShown("Tell Otto the VIN, or ask him to read the car.")
        assertNotShown("Check another car", "Read with adapter")
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun aFailedMileageOrVinReadSaysNotReadAndNotThatTheCarHasNone() {
        show(checked(scan = clearedRecently.copy(vin = null, odometer = GuestOdometer.NotRead("timed out"))))
        assertRow("Mileage", "Not read")
        assertRow("VIN", "Not read")
        assertNotShown("Not shared by the car", "The car gave none")
    }

    @Test
    fun aCarThatReportsNoOdometerIsSaidNotToShareIt() {
        show(checked(scan = clearedRecently.copy(odometer = GuestOdometer.NotReported)))
        assertRow("Mileage", "Not shared by the car")
    }

    @Test
    fun aPendingCodeShowsWithAWordThatTheStoredCodesWereNotRead() {
        val pending = misfireCode.copy(pendingOnly = true)
        show(checked(scan = clearedRecently.copy(codes = listOf(pending), storedCodesRead = false, prePurchase = null)))
        assertShown("Codes not read", "its stored codes didn't come through", "P0301")
        assertRow("Stored codes", "Not read")
        assertNotShown("1 pending code")
    }
}
