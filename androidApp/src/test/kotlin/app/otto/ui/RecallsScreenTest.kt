package app.otto.ui

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.cartools.RecallsShown
import app.otto.garage.SavedCar
import app.otto.model.CriticalDetail
import app.otto.theme.OttoTheme
import app.otto.voice.KnowledgePack
import app.otto.voice.OwnerReports
import app.otto.voice.VehicleKey
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rGB")
class RecallsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val vehicle = VehicleKey("Ford", "F-150", 2017)
    private val taps = mutableListOf<String>()

    private fun show(shown: RecallsShown, car: SavedCar = truck) = compose.setContent {
        OttoTheme { RecallsScreen(car, shown, onTryAgain = { taps += "again" }, onEditDetails = { taps += "edit" }, onBack = {}) }
    }

    private fun show(pack: KnowledgePack) = show(RecallsShown.Shown(vehicle, pack))

    private fun reach(text: String) {
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertExists()
    }

    @Test
    fun recallsAreCountedAndNeverPromisedToIncludeThisCar() {
        show(truckPack)
        compose.onNodeWithText("2017 Ford F-150").assertExists()
        compose.onNodeWithText("2 recalls for this model").assertExists()
        compose.onNodeWithText("Not every car of this model is included. Check your VIN to see if yours is. A dealer does the repair for free.").assertExists()
    }

    @Test
    fun oneRecallIsCountedAsOne() {
        show(truckPack.copy(recalls = listOf(cameraRecall)))
        compose.onNodeWithText("1 recall for this model").assertExists()
    }

    @Test
    fun aRecallSaysWhatIsWrongTheRiskTheFixAndItsCampaign() {
        show(truckPack)
        reach("Don't drive it until it's fixed.")
        reach("The driver's air bag inflator can break apart when the air bag opens.")
        reach("Metal pieces can hit the people in the car.")
        reach("Dealers replace the inflator, free of charge.")
        reach("Reported 12 Mar 2021 · Campaign 21V123000")
        reach("Fixed by a software update over the air.")
    }

    @Test
    fun parkOutsideHasItsOwnWarning() {
        show(truckPack.copy(recalls = listOf(cameraRecall.copy(parkOutside = true))))
        reach("Park it outside, away from buildings, until it's fixed.")
    }

    @Test
    fun aRecallNamesItsModelsOnlyWhenTheRecordsCoverMoreThanOne() {
        val names = listOf("F-150", "F-150 Hybrid")
        show(truckPack.copy(filedUnder = names, recalls = listOf(airbagRecall.copy(filedUnder = names))))
        reach("Filed under F-150 and F-150 Hybrid")
    }

    @Test
    fun complaintsAreCountedByPartAndCalledUnchecked() {
        show(truckPack)
        reach("Owners filed 1,412 complaints about this model. Nobody has checked them, and they don't say what's wrong with your car.")
        reach("140 complaints · 2 crashes · 1 fire")
        reach("1 complaint")
    }

    @Test
    fun noRecallsIsNeverGivenAsGoodNews() {
        show(truckPack.copy(recalls = emptyList(), ownerReports = OwnerReports(0, emptyList())))
        compose.onNodeWithText("None listed for this model").assertExists()
        compose.onNodeWithText("That doesn't mean your car has none. A dealer can check your VIN to be sure.").assertExists()
        reach("Owners filed no complaints about this model.")
    }

    @Test
    fun oldRecordsSayTheirDate() {
        show(truckPack.copy(stale = true))
        compose.onNodeWithText("The agency didn't answer just now, so this is from 22 Dec 2026. A newer recall may be missing.").assertExists()
        reach("From NHTSA, the US safety agency. Read 22 Dec 2026.")
    }

    @Test
    fun theVinCheckOpensTheAgencysPage() {
        show(truckPack)
        compose.onNodeWithText("Check your VIN at NHTSA").performClick()
        val opened = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW to "https://www.nhtsa.gov/recalls", opened.action to opened.dataString)
    }

    @Test
    fun missingDetailsAreNamedAndLeadToTheForm() {
        show(RecallsShown.DetailsNeeded(listOf(CriticalDetail.Make, CriticalDetail.Model, CriticalDetail.Year)), car("GTI"))
        compose.onNodeWithText("Otto needs the make, model and year first.").assertExists()
        compose.onNodeWithText("Edit details").performClick()
        assertEquals(listOf("edit"), taps)
    }

    @Test
    fun oneMissingDetailIsNamedAlone() {
        show(RecallsShown.DetailsNeeded(listOf(CriticalDetail.Year)))
        compose.onNodeWithText("Otto needs the year first.").assertExists()
    }

    @Test
    fun aModelTheAgencyDoesNotListIsNotCalledFreeOfRecalls() {
        show(RecallsShown.NotMatched(vehicle))
        compose.onNodeWithText("The agency lists no 2017 Ford F-150. It may use another name, or the car isn't sold in the US. This doesn't mean there are no recalls.").assertExists()
    }

    @Test
    fun recordsThatCouldNotBeReadCanBeAskedForAgain() {
        show(RecallsShown.Unavailable(vehicle))
        compose.onNodeWithText("Couldn't get the records just now. This doesn't mean there are no recalls.").assertExists()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(listOf("again"), taps)
    }

    @Test
    fun whileItLoadsItSaysWhatItIsDoing() {
        show(RecallsShown.Loading)
        compose.onNodeWithText("Checking the safety agency's records.").assertExists()
    }
}
