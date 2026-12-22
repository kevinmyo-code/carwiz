package app.otto.ui

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.cartools.CodeFactsShown
import app.otto.cartools.FrameLookup
import app.otto.cartools.frameFor
import app.otto.garage.DriveTrend
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.FreezeFrame
import app.otto.theme.OttoTheme
import app.otto.voice.CarCode
import app.otto.voice.PlaybookLookup
import app.otto.voice.TestRun
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TroubleCodeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var backs = 0

    private var looks = 0

    private fun show(lookup: FrameLookup, trend: DriveTrend? = null, facts: CodeFactsShown = CodeFactsShown.Loading, callLive: Boolean = false) = compose.setContent {
        OttoTheme { TroubleCodeScreen(leanCode, null, setOf(CodeKind.Stored), facts, lookup, trend, if (callLive) null else ({ looks++ }), onBack = { backs++ }) }
    }

    private fun showFacts(playbook: PlaybookLookup) = show(FrameLookup.NotRead, facts = CodeFactsShown.Shown(playbook))

    private fun reach(text: String, partly: Boolean = false) {
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text, substring = partly))
        compose.onNodeWithText(text, substring = partly).assertExists()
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
        compose.onNodeWithText("When the code set").assertExists()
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
    fun theNotesListTheCausesTheFixItsCostAndTheOtherCodes() {
        showFacts(PlaybookLookup.Found(leanFacts))
        reach("What usually causes it")
        reach("A vacuum leak")
        reach("Usually $150 to $1,400 in the US")
        reach("Also covers P0174, P2187")
    }

    @Test
    fun theTestSaysHowManyStepsAreLeft() {
        showFacts(PlaybookLookup.Found(leanFacts))
        reach("Test it yourself")
        reach("2 steps left")
    }

    @Test
    fun aColdEngineSaysHowWarmTheTestNeedsIt() {
        showFacts(PlaybookLookup.Found(leanFacts.testing(TestRun.NotWarm(degrees(40.0), degrees(70.0)))))
        reach("Engine at 40 °C. Warm it to 70 °C first.")
    }

    @Test
    fun aTestThatCannotRunGivesTheReasonAsASentence() {
        showFacts(PlaybookLookup.Found(leanFacts.testing(TestRun.CannotRun("the adapter is not connected"))))
        reach("The adapter is not connected.")
    }

    @Test
    fun aVerdictShowsEachBankWithWhatWasMeasured() {
        showFacts(PlaybookLookup.Found(leanFacts.testing(leanVerdict)))
        reach("Bank 1: the trim comes back to normal, which points to a vacuum leak")
        reach("Trim at idle +16.4 %, trim at 2,500 rpm +5.5 %")
        reach("Bank 2: no leak shows")
    }

    @Test
    fun bulletinsAndOwnerReportsNameTheirSource() {
        showFacts(PlaybookLookup.Found(leanFacts))
        reach("Repair bulletins")
        reach("Bulletin 18-042-20")
        reach("What owners report")
    }

    @Test
    fun aCodeWithNoNotesSaysToCallAndStillShowsItsBulletins() {
        showFacts(PlaybookLookup.NoPlaybook(CarCode("P0171", "System Too Lean Bank 1"), bulletins = leanFacts.bulletins))
        reach("Otto has no repair notes for this code. Call him and he can look deeper.")
        reach("Bulletin 18-042-20")
        compose.onNodeWithText("The fix").assertDoesNotExist()
    }

    @Test
    fun aDeeperLookStartsACall() {
        show(FrameLookup.NoneForCode)
        compose.onNodeWithText("Otto calls and digs into this code.").assertExists()
        compose.onNodeWithText("Take a deeper look").performClick()
        assertEquals(1, looks)
    }

    @Test
    fun whileACallIsLiveThereIsNoDeeperLook() {
        show(FrameLookup.NoneForCode, callLive = true)
        compose.onNodeWithText("Take a deeper look").assertDoesNotExist()
    }

    @Test
    fun backLeavesTheScreen() {
        show(FrameLookup.NoneForCode)
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }
}
