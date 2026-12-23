package app.otto.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.backend.AccountState
import app.otto.settings.Appearance
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import app.otto.voice.OttoVoice
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val chosen = mutableListOf<Appearance>()
    private val voiceChoices = mutableListOf<OttoVoice>()
    private val helpChoices = mutableListOf<Boolean>()
    private val rememberChoices = mutableListOf<Boolean>()
    private var memoryOpened = 0
    private var pastCallsOpened = 0
    private val helpImproveRow = isToggleable() and hasText("Help improve Otto")
    private val rememberRow = isToggleable() and hasText("Remember between calls")
    private var uploadAsks = 0
    private val recallChoices = mutableListOf<Boolean>()
    private val carAlertChoices = mutableListOf<Boolean>()
    private var noticesOpened = 0
    private var reportsOpened = 0

    private fun show(
        appearance: Appearance,
        dark: Boolean = false,
        voice: OttoVoice = OttoVoice.Standard,
        voices: List<OttoVoice> = emptyList(),
        helpImprove: Boolean = true,
        recallAlerts: Boolean = true,
        carAlerts: Boolean = true,
        remembers: Boolean = true,
        pastCalls: PastCalls = PastCalls.Kept(emptyList()),
        deleteUploads: DeleteUploads = DeleteUploads.Closed,
    ) = compose.setContent {
        OttoTheme(dark) {
            SettingsScreen(
                appearance = appearance,
                onChoose = { chosen += it },
                voice = voice,
                voices = voices,
                onChooseVoice = { voiceChoices += it },
                helpImprove = helpImprove,
                onHelpImprove = { helpChoices += it },
                recallAlerts = recallAlerts,
                onRecallAlerts = { recallChoices += it },
                carAlerts = carAlerts,
                onCarAlerts = { carAlertChoices += it },
                remembers = remembers,
                onRemembers = { rememberChoices += it },
                onOpenMemory = { memoryOpened++ },
                pastCalls = pastCalls,
                onPastCalls = { pastCallsOpened++ },
                account = AccountView(AccountState.SignedOut),
                accountActions = noAccountActions,
                deleteData = DeleteData.Closed,
                deleteDataActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
                deleteUploads = deleteUploads,
                deleteUploadsActions = DeleteDataActions(onAsk = { uploadAsks++ }, onDelete = {}, onClose = {}),
                onReportIssue = { reportsOpened++ },
                onNotices = { noticesOpened++ },
                onTrialCode = { false },
                onBack = {},
                modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
            )
        }
    }

    @Test
    fun pastCallsOpensFromSettingsWithTheLastCall() {
        show(Appearance.Dark, pastCalls = PastCalls.Kept(listOf(pastCall(car = "GTI"), pastCall(car = "Mum's Corolla"))))
        compose.onNodeWithText("GTI", substring = true).assertExists()
        compose.onNodeWithText("Mum's Corolla", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Past calls").performClick()
        assertEquals(1, pastCallsOpened)
    }

    @Test
    fun withNoCallsThePastCallsRowSaysSo() {
        show(Appearance.Dark)
        compose.onNodeWithText("No calls yet.").assertExists()
    }

    @Test
    fun anUnreadableHistoryIsNotShownAsNoCalls() {
        show(Appearance.Dark, pastCalls = PastCalls.Unreadable)
        compose.onNodeWithText("Otto could not read your past calls.").assertExists()
        compose.onNodeWithText("No calls yet.").assertDoesNotExist()
    }

    @Test
    fun onlyTheSavedAppearanceIsSelected() {
        show(Appearance.Dark)
        compose.onNodeWithText("Dark").assertIsSelected()
        compose.onNodeWithText("Follow system").assertIsNotSelected()
        compose.onNodeWithText("Light").assertIsNotSelected()
    }

    @Test
    fun eachOptionSaysWhatItLooksLike() {
        show(Appearance.FollowSystem)
        compose.onNodeWithText("Uses the dark or light setting of your phone").assertExists()
        compose.onNodeWithText("For night and the garage").assertExists()
        compose.onNodeWithText("For daylight").assertExists()
    }

    @Test
    fun tappingAnOptionChoosesIt() {
        show(Appearance.FollowSystem)
        compose.onNodeWithText("Light").performScrollTo().performClick()
        assertEquals(listOf(Appearance.Light), chosen)
    }

    @Test
    fun withOneVoiceThereIsNoVoiceToChoose() {
        show(Appearance.FollowSystem)
        compose.onNodeWithText("Otto's voice").assertDoesNotExist()
        compose.onNodeWithText("American").assertDoesNotExist()
        compose.onNodeWithText("Singaporean").assertDoesNotExist()
    }

    @Test
    fun withTwoVoicesTheSpokenOneIsSelectedAndTappingTheOtherChoosesIt() {
        show(Appearance.FollowSystem, voice = OttoVoice.Singaporean, voices = OttoVoice.entries)
        compose.onNodeWithText("Otto's voice").performScrollTo().assertExists()
        compose.onNodeWithText("The first choice on phones in Singapore.").assertExists()
        compose.onNodeWithText("Singaporean").assertIsSelected()
        compose.onNodeWithText("Otto's original voice.").assertIsNotSelected().performScrollTo().performClick()
        assertEquals(listOf(OttoVoice.Standard), voiceChoices)
    }

    @Test
    fun helpImproveOttoSaysWhetherItIsOn() {
        show(Appearance.FollowSystem, helpImprove = true)
        compose.onNodeWithText("Help improve Otto").performScrollTo()
        compose.onNode(helpImproveRow).assertIsOn().assert(hasText("On"))
    }

    @Test
    fun tappingRecallAlertsWhenOnTurnsThemOff() {
        show(Appearance.FollowSystem, recallAlerts = true)
        compose.onNode(isToggleable() and hasText("Recall alerts")).performScrollTo().assertIsOn().performClick()
        assertEquals(listOf(false), recallChoices)
    }

    @Test
    fun carAlertsSitUnderRecallAlertsAndSayWhatOffMeans() {
        show(Appearance.FollowSystem)
        val row = compose.onNode(isToggleable() and hasText("Car alerts")).performScrollTo()
        row.assert(hasText("Off means no warning, also for an overheating engine.", substring = true))
        assertTrue(compose.onNode(isToggleable() and hasText("Recall alerts")).getBoundsInRoot().top < row.getBoundsInRoot().top)
    }

    @Test
    fun tappingCarAlertsWhenOnTurnsThemOff() {
        show(Appearance.FollowSystem, carAlerts = true)
        compose.onNode(isToggleable() and hasText("Car alerts")).performScrollTo().assertIsOn().performClick()
        assertEquals(listOf(false), carAlertChoices)
    }

    @Test
    fun tappingHelpImproveOttoTurnsItOff() {
        show(Appearance.FollowSystem, helpImprove = true)
        compose.onNodeWithText("Help improve Otto").performScrollTo().performClick()
        assertEquals(listOf(false), helpChoices)
    }

    @Test
    fun tappingHelpImproveOttoWhenOffTurnsItOn() {
        show(Appearance.FollowSystem, helpImprove = false)
        compose.onNode(helpImproveRow).assertIsOff().assert(hasText("Off"))
        compose.onNodeWithText("Help improve Otto").performScrollTo().performClick()
        assertEquals(listOf(true), helpChoices)
    }

    @Test
    fun theSwitchIsDrawnOnInDark() {
        show(Appearance.Dark, dark = true, helpImprove = true)
        compose.onNode(helpImproveRow).performScrollTo()
        compose.activity.screen("settings-help-on-dark").assertShows(OttoColors.Dark.ink)
    }

    @Test
    fun theSwitchIsDrawnOffInLight() {
        show(Appearance.Light, dark = false, helpImprove = false)
        compose.onNode(helpImproveRow).performScrollTo()
        compose.activity.screen("settings-help-off-light").assertShows(OttoColors.Light.line)
    }

    @Test
    @Config(qualifiers = "w360dp-h1700dp-xhdpi")
    fun theDarkThemeDrawsTheGraphitePage() {
        show(Appearance.Dark, dark = true)
        compose.activity.screen("settings-whole-dark").assertCorner(OttoColors.Dark.page)
    }

    @Test
    @Config(qualifiers = "w360dp-h1700dp-xhdpi")
    fun theLightThemeDrawsTheGreyWhitePage() {
        show(Appearance.Light, dark = false)
        compose.activity.screen("settings-whole-light").assertCorner(OttoColors.Light.page)
    }

    @Test
    fun rememberBetweenCallsSaysWhetherItIsOnAndTurnsOff() {
        show(Appearance.FollowSystem, remembers = true)
        compose.onNode(rememberRow).performScrollTo().assertIsOn().assert(hasText("On")).performClick()
        assertEquals(listOf(false), rememberChoices)
    }

    @Test
    fun rememberBetweenCallsTurnsOnWhenOff() {
        show(Appearance.FollowSystem, remembers = false)
        compose.onNode(rememberRow).performScrollTo().assertIsOff().assert(hasText("Off")).performClick()
        assertEquals(listOf(true), rememberChoices)
    }

    @Test
    fun whatOttoRemembersOpensFromYourDataBesideDeleteMyData() {
        show(Appearance.FollowSystem)
        compose.onNodeWithText("Delete my data").performScrollTo().assertExists()
        compose.onNodeWithText("What Otto remembers").performScrollTo().performClick()
        assertEquals(1, memoryOpened)
    }

    @Test
    fun deleteMyUploadedTranscriptsSitsBesideDeleteMyDataAndAsksFirst() {
        show(Appearance.FollowSystem)
        compose.onNodeWithText("Delete my data").performScrollTo().assertExists()
        compose.onNodeWithText("Delete my uploaded transcripts").performScrollTo().performClick()
        assertEquals(1, uploadAsks)
    }

    @Test
    fun openSourceNoticesOpensFromAbout() {
        show(Appearance.FollowSystem)
        compose.onNodeWithText("About").performScrollTo().assertExists()
        compose.onNodeWithText("Open source notices").performScrollTo().performClick()
        assertEquals(1, noticesOpened)
    }

    @Test
    fun reportAnIssueOpensFromHelp() {
        show(Appearance.FollowSystem)
        compose.onNodeWithText("Help").performScrollTo().assertExists()
        compose.onNodeWithText("Report an issue").performScrollTo().performClick()
        assertEquals(1, reportsOpened)
    }

    @Test
    fun theDeleteUploadsSheetSaysWhatItDeletesAndWhenItFailed() {
        show(Appearance.FollowSystem, deleteUploads = DeleteUploads.Asking(failed = true))
        compose.onNodeWithText("Delete uploaded transcripts?").assertExists()
        compose.onNodeWithText("Nothing was deleted. Otto could not save your request on this phone. Try again.").assertExists()
        compose.onNodeWithText("Try again").assertExists()
    }

    @Test
    fun theDeleteUploadsSheetSaysTheServerCopiesGoWhenThePhoneIsBackOnline() {
        show(Appearance.FollowSystem, deleteUploads = DeleteUploads.DeletedWhenOnline)
        compose.onNodeWithText("Your uploaded transcripts will be deleted").assertExists()
        compose.onNodeWithText("Done").assertExists()
    }
}
