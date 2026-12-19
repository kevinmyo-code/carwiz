package app.otto.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShareLogbookScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val made = mutableListOf<PrintedLogbook>()
    private var outcome = PdfOutcome.Shared
    private val belt = ServiceEntry(
        checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")),
        DoneWhen.On(LocalDate.parse("2026-11-02")),
        Miles(63_000),
        EntrySource.App,
        EntryDetails(Money.ofCents(14_800), DoneBy.of("Midas on Main St"), EntryNote.of("Gates belt")),
    )

    private fun oil(day: String) = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse(day)), Miles(61_500), EntrySource.Call)

    private val gti = car("GTI", reads(stored = codes("P0420"))).copy(vin = corollaVin, maintenance = MaintenanceLog(listOf(belt)))

    private fun show(car: SavedCar) = compose.setContent {
        OttoTheme {
            ShareLogbookScreen(car, Units.UsCustomary, onMakePdf = { made += it; outcome }, onBack = {})
        }
    }

    private fun flip(name: String) = compose.onNodeWithText(name).performScrollTo().performClick()

    private fun seen(text: String) = compose.onNodeWithText(text, substring = true).performScrollTo().assertExists()

    private fun unseen(text: String) = compose.onNodeWithText(text, substring = true).assertDoesNotExist()

    @Test
    fun theTitleNamesTheCarAndSaysWhatTheScreenMakes() {
        show(gti)
        compose.onNodeWithText("Share logbook").assertExists()
        compose.onAllNodesWithText("GTI").onFirst().assertExists()
        compose.onNodeWithText("A PDF for a buyer. You choose what it shows.").assertExists()
        seen("Service logbook")
    }

    @Test
    fun theBuyerSeesOnlyTheWorkUntilASwitchIsTurnedOn() {
        show(gti)
        seen("VIN not shown")
        seen("Replaced the serpentine belt")
        unseen("Done by")
        unseen("P0420")
        unseen("2T1BURHE0JC000001")
    }

    @Test
    fun theVinSwitchShowsTheVin() {
        show(gti)
        flip("VIN")
        seen("VIN 2T1BURHE0JC000001")
        unseen("VIN not shown")
    }

    @Test
    fun theDetailsSwitchShowsWhoDidTheWorkTheNoteAndTheCost() {
        show(gti)
        flip("Details")
        seen("Done by Midas on Main St · Gates belt")
        seen(costText(checkNotNull(Money.ofCents(14_800))))
    }

    @Test
    fun theCodesSwitchAddsTheCodesScansFound() {
        show(gti)
        flip("Codes")
        seen("P0420")
        compose.onNodeWithText("Code").assertExists()
    }

    @Test
    fun thePreviewShowsThreeRowsAndCountsTheRest() {
        show(gti.copy(maintenance = MaintenanceLog(listOf(belt, oil("2026-01-05"), oil("2026-04-05"), oil("2026-07-05"), oil("2026-10-05")))))
        seen("and 2 more")
        seen("5 entries")
    }

    @Test
    fun aCarWithNothingToShareCannotMakeAPdf() {
        show(car("GTI", reads(stored = codes("P0420"))))
        seen("No entries yet")
        compose.onNodeWithText("Make PDF").assertIsNotEnabled()
    }

    @Test
    fun makePdfHandsOverThePageTheBuyerSees() {
        show(gti)
        flip("VIN")
        compose.onNodeWithText("Make PDF").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals(listOf("VIN 2T1BURHE0JC000001"), made.map { it.vin })
        assertEquals(listOf("Replaced the serpentine belt"), made.single().rows.map { it.what })
    }

    @Test
    fun aPdfThatCouldNotBeMadeSaysSo() {
        outcome = PdfOutcome.Failed
        show(gti)
        compose.onNodeWithText("Make PDF").performClick()
        compose.onNodeWithText("Could not make the PDF. Try again.").assertExists()
    }
}
