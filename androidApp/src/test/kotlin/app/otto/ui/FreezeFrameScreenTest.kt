package app.otto.ui

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.cartools.FrameLookup
import app.otto.cartools.frameFor
import app.otto.garage.DriveTrend
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.FreezeFrame
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FreezeFrameScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var backs = 0

    private fun show(lookup: FrameLookup, trend: DriveTrend? = null) = compose.setContent {
        OttoTheme { FreezeFrameScreen(leanCode, null, setOf(CodeKind.Stored), lookup, trend, onBack = { backs++ }) }
    }

    private fun lookupFor(frame: FreezeFrame) = car("Civic", reads(stored = codes("P0171")).saving(frame)).frameFor(leanCode, Units.Metric)

    @Test
    fun aValueOutsideItsNormalRangeIsMarkedHighOrLow() {
        show(lookupFor(idlingLeanFrame))
        compose.onNode(hasText("Long term fuel trim bank 1") and hasText("High") and hasText("+14.1")).assertExists()
        compose.onNode(hasText("Mass air flow") and hasText("Low") and hasText("0.5")).assertExists()
        compose.onNode(hasText("Coolant temperature") and hasText("88")).assertExists()
        compose.onNode(hasText("Coolant temperature") and (hasText("High") or hasText("Low"))).assertDoesNotExist()
    }

    @Test
    fun aValueTheCarCouldNotReadSaysSo() {
        show(lookupFor(idlingLeanFrame))
        compose.onNode(hasText("Throttle position") and hasText("Not read")).assertExists()
    }

    @Test
    fun theCodeSaysHowTheEngineWasRunningAndWhenTheScanReadIt() {
        show(lookupFor(idlingLeanFrame))
        compose.onNodeWithText("System Too Lean Bank 1").assertExists()
        compose.onNodeWithText("Idling when the code set. Read by the scan on", substring = true).assertExists()
        compose.onNodeWithText("The shaded part is normal for an idling engine").assertExists()
    }

    @Test
    fun theTrendNamesItsReadingAndMarksWhenTheCodeSet() {
        show(lookupFor(idlingLeanFrame), leanTrend)
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Long trim, bank 1, over 3 weeks"))
        compose.onNodeWithText("Code set").assertExists()
        compose.onNodeWithText("Today").assertExists()
    }

    @Test
    fun withNoTrendThereIsNoTrendBlock() {
        show(lookupFor(idlingLeanFrame))
        compose.onNodeWithText("over 3 weeks", substring = true).assertDoesNotExist()
    }

    @Test
    fun aCodeWithNoSavedFrameSaysSoInOneLine() {
        show(FrameLookup.NoneForCode)
        compose.onNodeWithText("The car saved no freeze frame for this code.").assertExists()
        compose.onNodeWithText("At that moment").assertDoesNotExist()
    }

    @Test
    fun aFrameNoScanReadIsNotCalledMissing() {
        show(FrameLookup.NotRead)
        compose.onNodeWithText("No scan has read a freeze frame for this code yet.").assertExists()
        compose.onNodeWithText("The car saved no freeze frame for this code.").assertDoesNotExist()
    }

    @Test
    fun backLeavesTheScreen() {
        show(FrameLookup.NoneForCode)
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }
}
