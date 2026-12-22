package app.otto.ui

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.DiagnosisState
import app.otto.garage.SavedCar
import app.otto.model.AnsweredBy
import app.otto.model.DriverAnswer
import app.otto.model.RepairWorked
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rUS-w360dp-h900dp")
class HealthHistoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    private fun show(car: SavedCar, callLive: Boolean = false) = compose.setContent {
        OttoTheme { HealthHistoryScreen(car.name, null, car.timeline(), callLive, onCall = { taps += "call" }, onShare = { taps += "share" }, onBack = { taps += "back" }) }
    }

    private fun find(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertExists()
    }

    private fun hear(description: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription(description))
        compose.onNodeWithContentDescription(description).assertExists()
    }

    @Test
    fun aRepairedCarSaysSinceWhenItIsCleanAndHowItsRepairsHeld() {
        show(repairedCar)
        compose.onNodeWithText("Daily driver, last 6 months").assertExists()
        find("No codes since Nov\u00A021")
        find("All clear on the last scan, Dec 20.")
        find("Gas cap replaced")
        find("Fixed it. P0456 stayed away.")
        find("Didn't fix it. P0171 came back Aug 16.")
        find("Earlier")
        find("Last seen Mar 2, 2026")
    }

    @Test
    fun eachLaneIsSpokenWithItsDates() {
        show(repairedCar)
        hear("Engine light. On Jul 14 to Jul 20. On Aug 16 to Aug 25")
        hear("P0171, ${meaning("P0171")}. Stored Jul 14 to Jul 25. Stored Aug 16 to Sep 5. Repair Jul 25. Repair Sep 5. Fixed Sep 5")
        hear("P0456, ${meaning("P0456")}. Pending Nov 10 to Nov 20. Repair Nov 21. Fixed Nov 21")
        hear("13 scans")
    }

    @Test
    fun aCarWithCodesOnSaysWhichAndSinceWhen() {
        show(troubledCar)
        compose.onNodeWithText("Old wagon, since Dec 8").assertExists()
        find("3 codes on, the first since Dec\u00A08")
        find("Found on the last scan, Dec 18.")
        hear("P0302, ${meaning("P0302")}. Pending Dec 8 to Dec 12. Stored Dec 12 to Dec 18. Repair Dec 14. On now")
        find("Too soon to tell. Otto checks it with each scan.")
        compose.onNodeWithText("Earlier").assertDoesNotExist()
    }

    @Test
    fun aRepairTheDriverJudgedSaysSo() {
        val said = { worked: RepairWorked -> DriverAnswer(worked, noon("2026-12-20"), AnsweredBy.Tap) }
        val worked = diagnosed("P0302", DiagnosisState.Fixed(repair("New ignition coil", "2026-12-14"), said(RepairWorked.Yes)))
        show(troubledCar.copy(diagnoses = listOf(worked)))
        find("You said it worked.")
    }

    @Test
    fun theCallPillCallsAboutTheCarOrReturnsToTheCall() {
        show(repairedCar)
        compose.onNodeWithText("About Daily driver").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf("call", "back"), taps)
    }

    @Test
    fun duringACallTheCallPillReturnsToIt() {
        show(repairedCar, callLive = true)
        compose.onNodeWithText("Return to call").performClick()
        assertEquals(listOf("call"), taps)
    }

    @Test
    fun theShareButtonOpensTheReportForABuyer() {
        show(repairedCar)
        compose.onNodeWithContentDescription("Share car history").performClick()
        assertEquals(listOf("share"), taps)
    }
}
