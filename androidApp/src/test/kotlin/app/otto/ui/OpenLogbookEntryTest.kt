package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.Garage
import app.otto.garage.deleteService
import app.otto.garage.editService
import app.otto.garage.entryName
import app.otto.garage.logService
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OpenLogbookEntryTest {
    @get:Rule
    val compose = createComposeRule()

    private val gti = CarId("gti")
    private val oil = entry("Oil change", LocalDate(2026, 9, 1))
    private val belt = entry("New belt", LocalDate(2026, 11, 2))
    private val tires = entry("New tires", LocalDate(2026, 10, 5))
    private val beltAt63 = belt.copy(mileage = Miles(63_000))
    private var garage by mutableStateOf(Garage().add(gti, "GTI").logService(gti, oil).logService(gti, belt).logService(gti, tires))
    private var route by mutableStateOf<Route>(Route.LogbookEntry(gti, belt.entryName))
    private val saves = ArrayDeque<(Garage) -> Garage>()
    private val entries get() = garage.car(gti)!!.maintenance.entries

    private fun entry(work: String, day: LocalDate) = ServiceEntry(checkNotNull(ServiceWork.Described.of(work)), DoneWhen.On(day), null, EntrySource.App)

    private fun show() = compose.setContent { OpenEntry() }

    @Composable
    private fun OpenEntry() {
        OttoTheme {
            CarPageRoute(
                route as Route.CarPage,
                garage.car(gti)!!,
                Units.UsCustomary,
                synced = true,
                LogbookActions(
                    onLog = {},
                    onEdit = { was, entry -> saves += { it.editService(gti, was, entry) } },
                    onDelete = { was -> saves += { it.deleteService(gti, was) } },
                    onIntervals = {},
                    onOdometer = {},
                ),
                onGo = { route = it },
            )
        }
    }

    private fun savesLand() {
        while (saves.isNotEmpty()) garage = saves.removeFirst()(garage)
        compose.waitForIdle()
    }

    private fun typeMileageAndSave() {
        compose.onNode(hasSetTextAction() and hasText("Mileage")).performTextReplacement("63,000")
        compose.onNodeWithText("Save changes").performClick()
        compose.waitForIdle()
    }

    @Test
    fun anEditSavedAfterAnotherPhoneDeletedAnEarlierEntryChangesTheOpenOne() {
        show()
        compose.onNodeWithText("Edit entry").performClick()
        garage = garage.deleteService(gti, oil)
        compose.waitForIdle()
        typeMileageAndSave()
        savesLand()
        assertEquals(listOf(beltAt63, tires), entries)
    }

    @Test
    fun aDeleteConfirmedAfterAnotherPhoneDeletedAnEarlierEntryRemovesTheOpenOne() {
        show()
        compose.onNodeWithText("Delete entry").performClick()
        garage = garage.deleteService(gti, oil)
        compose.waitForIdle()
        compose.onNodeWithText("Delete").performClick()
        savesLand()
        assertEquals(listOf(tires), entries)
        assertEquals(Route.Logbook(gti), route)
    }

    @Test
    fun anEditedEntryStaysOpenUntilItsSaveLandsAndThenShowsTheEdit() {
        show()
        compose.onNodeWithText("Edit entry").performClick()
        typeMileageAndSave()
        assertIs<Route.LogbookEntry>(route)
        compose.onNodeWithText("New belt").assertExists()
        compose.onNodeWithText("63,000 mi").assertDoesNotExist()
        savesLand()
        assertIs<Route.LogbookEntry>(route)
        compose.onNodeWithText("New belt").assertExists()
        compose.onNodeWithText("63,000 mi").assertExists()
    }

    @Test
    fun anEntryAnotherPhoneDeletedClosesItsPage() {
        show()
        garage = garage.deleteService(gti, belt)
        compose.waitForIdle()
        assertEquals(Route.Logbook(gti), route)
    }

    @Test
    fun anEditOfAnEntryThatWentBeforeItsSaveIsKeptAsANewEntry() {
        show()
        compose.onNodeWithText("Edit entry").performClick()
        typeMileageAndSave()
        garage = garage.deleteService(gti, belt)
        savesLand()
        assertEquals(listOf(oil, tires, beltAt63), entries)
    }

    @Test
    fun whatTheUserTypesStaysWhenAnotherPhoneEditsTheEntryAndTheLogbookKeepsBothEdits() {
        val beltAt62 = belt.copy(mileage = Miles(62_000))
        show()
        compose.onNodeWithText("Edit entry").performClick()
        compose.onNode(hasSetTextAction() and hasText("Mileage")).performTextReplacement("63,000")
        garage = garage.editService(gti, belt, beltAt62)
        compose.waitForIdle()
        compose.onNode(hasSetTextAction() and hasText("63,000")).assertExists()
        compose.onNodeWithText("Save changes").performClick()
        savesLand()
        assertEquals(listOf(oil, beltAt62, tires, beltAt63), entries)
    }

    @Test
    fun whatTheUserTypedOutlivesARotationAfterAnotherPhoneDeletedTheEntry() {
        val rotation = StateRestorationTester(compose)
        rotation.setContent { OpenEntry() }
        compose.onNodeWithText("Edit entry").performClick()
        compose.onNode(hasSetTextAction() and hasText("Mileage")).performTextReplacement("63,000")
        garage = garage.deleteService(gti, belt)
        compose.waitForIdle()
        rotation.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction() and hasText("63,000")).assertExists()
        compose.onNodeWithText("Save changes").performClick()
        savesLand()
        assertEquals(listOf(oil, tires, beltAt63), entries)
    }

    @Test
    fun cancellingTheEditOfAnEntryThatWentClosesItsPageAndChangesNothing() {
        show()
        compose.onNodeWithText("Edit entry").performClick()
        compose.waitForIdle()
        garage = garage.deleteService(gti, belt)
        compose.waitForIdle()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertEquals(listOf(oil, tires), entries)
        assertEquals(Route.Logbook(gti), route)
    }

    @Test
    fun deletingTheOpenEntrySaysThatItGoesOnAllPhones() {
        show()
        compose.onNodeWithText("Delete entry").performClick()
        compose.onNodeWithText("You're signed in, so this happens on all your phones.").assertExists()
    }
}
