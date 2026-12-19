package app.otto.ui

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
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

    private fun show(entry: ServiceEntry, units: Units = Units.UsCustomary) = compose.setContent {
        OttoTheme { LogbookEntryScreen("GTI", entry, units, onEdit = { edits += it }, onDelete = { deletes++ }, onBack = {}) }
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
