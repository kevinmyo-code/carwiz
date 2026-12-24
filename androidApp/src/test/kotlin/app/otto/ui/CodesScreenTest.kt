package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.ClearEnd
import app.otto.garage.ClearRefusal
import app.otto.garage.CodeClear
import app.otto.garage.CodesStep
import app.otto.garage.SavedCar
import app.otto.garage.ScanMiss
import app.otto.obd.DtcCode
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CodesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()
    private val lean = DtcCode.parse("P0171")!!
    private var step by mutableStateOf<CodesStep>(CodesStep.Idle)

    private fun show(car: SavedCar = car("GTI", reads(stored = codes("P0171"))), picked: Boolean = true) = compose.setContent {
        OttoTheme {
            CodesScreen(
                car = car,
                picked = picked,
                step = step,
                actions = CodesActions({ taps += "scan" }, { taps += "clear" }, { taps += "confirm" }, { taps += "cancel" }),
                onOpenCode = { taps += "open ${it.value}" },
                onShare = { taps += "share" },
                onAdapter = { taps += "adapter" },
                onBack = {},
            )
        }
    }

    @Test
    fun theButtonsScanAndAskToClear() {
        show()
        compose.onNodeWithText("Scan codes").performClick()
        compose.onNodeWithText("Clear codes").performClick()
        assertEquals(listOf("scan", "clear"), taps)
    }

    @Test
    fun aScannedCarOffersToShareTheScan() {
        show()
        compose.onNodeWithText("Share scan").performClick()
        assertEquals(listOf("share"), taps)
    }

    @Test
    fun aCarThatWasNeverScannedHasNoScanToShare() {
        show(car("GTI"))
        compose.onNodeWithText("Share scan").assertDoesNotExist()
    }

    @Test
    fun aCarThatWasNeverScannedHasNoCodesToClear() {
        show(car("GTI"))
        compose.onNodeWithText("Clear codes").assertDoesNotExist()
        compose.onNodeWithText("Scan codes").assertExists()
    }

    @Test
    fun withoutAnAdapterAFailedScanAndARefusedClearOpenTheAdapterPage() {
        step = CodesStep.ScanFailed(ScanMiss.NoAdapter)
        show()
        compose.onNodeWithText("OBD adapter").performClick()
        step = CodesStep.Refused(ClearRefusal.NoAdapter)
        compose.waitForIdle()
        compose.onNodeWithText("OBD adapter").performClick()
        step = CodesStep.ScanFailed(ScanMiss.NoAnswer)
        compose.waitForIdle()
        compose.onNodeWithText("OBD adapter").assertDoesNotExist()
        assertEquals(listOf("adapter", "adapter"), taps)
    }

    @Test
    fun aCarThatIsNotSelectedHasNoClearButtonAndSaysWhy() {
        show(picked = false)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Otto clears codes only on the car you picked. Pick GTI on the home screen to clear its codes."))
        compose.onNodeWithText("Clear codes").assertDoesNotExist()
    }

    @Test
    fun theAskNamesTheStoredCodeTheCarReadNowAndWarnsBeforeTheClear() {
        step = CodesStep.Asking(listOf(lean))
        show(car("GTI", reads()))
        compose.onNodeWithText("The car stores this code.").assertExists()
        compose.onNodeWithText("P0171").assertExists()
        compose.onNodeWithText("Clearing erases it", substring = true).assertExists()
        compose.onNodeWithText("fail an emissions test", substring = true).assertExists()
        compose.onNodeWithText("the light will come back", substring = true).assertExists()
    }

    @Test
    fun theAskConfirmsOrCancels() {
        step = CodesStep.Asking(listOf(lean))
        show()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf("cancel"), taps)
    }

    @Test
    fun whileTheClearRunsBothButtonsAreOff() {
        step = CodesStep.Clearing
        show()
        compose.onNodeWithText("Clearing. Keep the ignition on.").assertExists()
        compose.onNodeWithText("Scan codes").assertIsNotEnabled()
        compose.onNodeWithText("Clear codes").assertIsNotEnabled()
    }

    @Test
    fun aClearedEndSaysTheFaultMayNotBeFixed() {
        step = CodesStep.Ended(CodeClear(Clock.System.now(), listOf(lean), ClearEnd.Cleared, null))
        show()
        compose.onNodeWithText("Codes cleared").assertExists()
        compose.onNodeWithText("That does not mean the fault is fixed", substring = true).assertExists()
    }

    @Test
    fun aRefusalAndAFailedScanSayWhy() {
        step = CodesStep.Refused(ClearRefusal.Moving)
        show()
        compose.onNodeWithText("The car is moving, so nothing was cleared. Try again once you're parked.").assertExists()
        step = CodesStep.ScanFailed(ScanMiss.NoAdapter)
        compose.onNodeWithText("No adapter is connected. Connect it on the OBD adapter page with the ignition on, then scan.").assertExists()
    }
}
