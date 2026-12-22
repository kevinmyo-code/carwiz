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
class ShareHistoryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val made = mutableListOf<PrintedHistory>()
    private val sheets = mutableListOf<String>()
    private var outcome = PdfOutcome.Shared
    private var gave = 0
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
            ShareHistoryScreen(car, Units.UsCustomary, HistorySharing({ made += it; outcome }, { sheets += it; outcome }), onGive = { gave++ }, onBack = {})
        }
    }

    private fun flip(name: String) = compose.onNodeWithText(name).performScrollTo().performClick()

    private fun seen(text: String) = compose.onAllNodesWithText(text, substring = true).onFirst().performScrollTo().assertExists()

    private fun unseen(text: String) = compose.onNodeWithText(text, substring = true).assertDoesNotExist()

    @Test
    fun theNewOwnerCanGetTheCarInTheirOwnOtto() {
        show(gti)
        compose.onNodeWithText("Give to the new owner").performScrollTo().performClick()
        assertEquals(1, gave)
    }

    @Test
    fun theTitleNamesTheCarAndSaysWhatTheScreenMakes() {
        show(gti)
        compose.onNodeWithText("Share car history").assertExists()
        compose.onAllNodesWithText("GTI").onFirst().assertExists()
        compose.onNodeWithText("A report for a buyer. You choose what it shows.").assertExists()
        seen("Car history report")
    }

    @Test
    fun aMakerCodeOttoCannotNameDoesNotTellTheBuyerToAskOtto() {
        show(car("GTI", reads(stored = codes("P1999"))))
        seen("Maker-specific code with no public meaning in Otto's list. Stored")
        unseen("Ask Otto")
    }

    @Test
    fun theBuyerSeesTheVinTheHealthAndTheWorkAndThatDetailsAreHidden() {
        show(gti)
        seen("VIN 2T1BURHE0JC000001")
        seen("P0420")
        seen("Replaced the serpentine belt")
        seen("Added by the owner")
        seen("The seller chose not to show: costs, shops, and notes.")
        unseen("Midas")
    }

    @Test
    fun whatTheSellerTurnsOffIsNamedOnTheReport() {
        show(gti)
        flip("VIN")
        flip("Health history")
        seen("VIN not shown")
        seen("The seller chose not to show: the VIN, the health history, costs, shops, and notes.")
        unseen("2T1BURHE0JC000001")
        unseen("P0420")
    }

    @Test
    fun theDetailsSwitchShowsWhoDidTheWorkTheNoteAndTheCost() {
        show(gti)
        flip("Details")
        seen("Added by the owner · Done by Midas on Main St · Gates belt")
        seen(costText(checkNotNull(Money.ofCents(14_800))))
        unseen("chose not to show")
    }

    @Test
    fun thePreviewShowsThreeRowsAndCountsTheRest() {
        show(gti.copy(scans = emptyList(), maintenance = MaintenanceLog(listOf(belt, oil("2026-01-05"), oil("2026-04-05"), oil("2026-07-05"), oil("2026-10-05")))))
        seen("and 2 more")
        seen("Otto has not scanned this car")
    }

    @Test
    fun aCarWithNothingToShareMakesNothing() {
        show(gti.copy(scans = emptyList(), maintenance = MaintenanceLog()))
        seen("No scans or entries yet")
        compose.onNodeWithText("Make PDF").assertIsNotEnabled()
        compose.onNodeWithText("Make spreadsheet").assertDoesNotExist()
    }

    @Test
    fun makePdfHandsOverThePageTheBuyerSees() {
        show(gti)
        flip("VIN")
        compose.onNodeWithText("Make PDF").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals("VIN not shown", made.single().facts.first())
        assertEquals(listOf("P0420", "Replaced the serpentine belt"), made.single().table?.rows?.map { it.what }?.sorted())
    }

    @Test
    fun theSpreadsheetSaysWhereEachRowCameFrom() {
        show(gti.copy(scans = emptyList()))
        flip("Details")
        compose.onNodeWithText("Make spreadsheet").performClick()
        compose.waitForIdle()
        assertEquals(
            "\uFEFFDate,Mileage,Description,Cost,Details,Source\r\n2026-11-02,63000,Replaced the serpentine belt,148,Done by Midas on Main St · Gates belt,Owner\r\n",
            sheets.single(),
        )
    }

    @Test
    fun aPdfThatCouldNotBeMadeSaysSo() {
        outcome = PdfOutcome.Failed
        show(gti)
        compose.onNodeWithText("Make PDF").performClick()
        compose.onNodeWithText("Could not make the PDF. Try again.").assertExists()
    }

    @Test
    fun aPdfWithNoSealSaysSo() {
        outcome = PdfOutcome.SharedWithoutSeal
        show(gti)
        compose.onNodeWithText("Make PDF").performClick()
        compose.onNodeWithText("Otto couldn't seal this PDF. Make it again when you're online.").assertExists()
    }
}
