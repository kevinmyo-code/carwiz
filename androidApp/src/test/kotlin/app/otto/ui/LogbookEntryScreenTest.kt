package app.otto.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.FixFor
import app.otto.garage.FixProblem
import app.otto.garage.LogbookFormRead
import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LogbookEntryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val edits = mutableListOf<ServiceEntry>()
    private var deletes = 0
    private val toldAt = Instant.parse("2026-12-13T09:00:00Z")
    private val fromACall = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(2, toldAt), Miles(61_503), EntrySource.Call)
    private val byHand = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(LocalDate.parse("2026-11-02")), null, EntrySource.App)

    private fun show(entry: ServiceEntry, units: Units = Units.UsCustomary, synced: Boolean = false) = compose.setContent {
        OttoTheme { LogbookEntryScreen("GTI", entry, units, synced, onEditing = {}, onEdit = { edits += it.entry }, onDelete = { deletes++ }, onBack = {}) }
    }

    @Test
    fun theEntryShowsWhatWasDoneItsDateMileageAndWhoAddedIt() {
        show(fromACall)
        compose.onNodeWithText("Oil change").assertExists()
        compose.onNodeWithText("GTI").assertExists()
        compose.onNodeWithText("About Oct 2026").assertExists()
        compose.onNodeWithText("61,503 mi").assertExists()
        compose.onNodeWithText("Added on a call").assertExists()
        compose.onNodeWithText("Edit entry").assertExists()
        compose.onNodeWithText("Delete entry").assertExists()
    }

    @Test
    fun anEntryWithNoMileageHasNoMileageTile() {
        show(byHand)
        compose.onNodeWithText("Nov 2, 2026").assertExists()
        compose.onNodeWithText("Mileage").assertDoesNotExist()
        compose.onNodeWithText("Added by you").assertExists()
    }

    @Test
    fun editingOpensTheSheetFilledInWithSaveChanges() {
        show(byHand)
        compose.onNodeWithText("Edit entry").performClick()
        compose.onNodeWithText("Logbook").assertExists()
        compose.onNode(hasSetTextAction() and hasText("Replaced the serpentine belt")).assertExists()
        compose.onNodeWithText("Save to logbook").assertDoesNotExist()
        compose.onNode(hasSetTextAction() and hasText("Mileage")).performTextReplacement("63,000")
        compose.onNodeWithText("Save changes").performClick()
        assertEquals(listOf(byHand.copy(mileage = Miles(63_000))), edits)
        compose.onNodeWithText("Save changes").assertDoesNotExist()
    }

    @Test
    fun fieldsLeftAloneKeepTheCallsItemRoughDateAndExactMiles() {
        show(fromACall, Units.Metric)
        compose.onNodeWithText("Edit entry").performClick()
        compose.onNodeWithText("Save changes").performClick()
        assertEquals(listOf(fromACall), edits)
    }

    @Test
    fun editingCanSayTheEntryFixedAnOpenProblem() {
        val saved = mutableListOf<LogbookFormRead.Ready>()
        val p0171 = checkNotNull(DtcCode.parse("P0171"))
        val lean = FixProblem(listOf(p0171), listOf(RepairKind.VacuumLeak, RepairKind.Other))
        compose.setContent {
            OttoTheme { LogbookEntryScreen("GTI", byHand, Units.UsCustomary, synced = false, onEditing = {}, onEdit = { saved += it }, onDelete = {}, onBack = {}, problems = listOf(lean)) }
        }
        compose.onNodeWithText("Edit entry").performClick()
        compose.onNodeWithText("P0171").performScrollTo().performClick()
        compose.onNodeWithText("Save changes").assertIsNotEnabled()
        compose.onNodeWithText("Vacuum leak").performScrollTo().performClick()
        compose.onNodeWithText("Save changes").performClick()
        assertEquals(listOf(LogbookFormRead.Ready(byHand, FixFor(p0171, RepairKind.VacuumLeak))), saved)
    }

    private val withDetails = byHand.copy(details = EntryDetails(Money.ofCents(14_850), DoneBy.of("Midas"), EntryNote.of("Gates belt")))

    @Test
    fun anEntryWithDetailsShowsItsCostWhoDidItAndNote() {
        show(withDetails)
        compose.onNodeWithText("Cost").assertExists()
        compose.onNodeWithText("$148.50").assertExists()
        compose.onNodeWithText("Who did it").assertExists()
        compose.onNodeWithText("Midas").assertExists()
        compose.onNodeWithText("Gates belt").assertExists()
    }

    @Test
    fun anEntryWithNoDetailsShowsNone() {
        show(byHand)
        listOf("Cost", "Who did it", "Note").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun moreDetailsOpensTheCostWhoDidItAndNoteFields() {
        show(byHand)
        compose.onNodeWithText("Edit entry").performClick()
        compose.onNode(hasSetTextAction() and hasText("Cost")).assertDoesNotExist()
        compose.onNodeWithText("More details").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Cost")).performTextReplacement("62.50")
        compose.onNode(hasSetTextAction() and hasText("Who did it")).performTextReplacement("Me")
        compose.onNodeWithText("Save changes").performClick()
        assertEquals(listOf(byHand.copy(details = EntryDetails(Money.ofCents(6_250), DoneBy.of("Me")))), edits)
    }

    @Test
    fun editingAnEntryWithDetailsShowsThemOpenAndKeepsThemWhenLeftAlone() {
        show(withDetails)
        compose.onNodeWithText("Edit entry").performScrollTo().performClick()
        compose.onNodeWithText("More details").assertDoesNotExist()
        compose.onNode(hasSetTextAction() and hasText("148.50")).assertExists()
        compose.onNodeWithText("Save changes").performClick()
        assertEquals(listOf(withDetails), edits)
    }

    @Test
    fun aCostThatIsNoAmountSaysHowToTypeIt() {
        show(byHand)
        compose.onNodeWithText("Edit entry").performClick()
        compose.onNodeWithText("More details").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Cost")).performTextReplacement("a lot")
        compose.onNodeWithText("Type the cost as an amount, such as 62.50.").assertExists()
    }

    @Test
    fun deletingAsksFirstAndKeepItKeepsTheEntry() {
        show(byHand)
        compose.onNodeWithText("Delete entry").performClick()
        compose.onNodeWithText("Delete this entry?").assertExists()
        compose.onNodeWithText("Otto stops counting it when it works out what is due.").assertExists()
        compose.onNodeWithText("Keep it").performClick()
        compose.onNodeWithText("Delete this entry?").assertDoesNotExist()
        assertEquals(0, deletes)
        compose.onNodeWithText("Delete entry").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, deletes)
    }
}
