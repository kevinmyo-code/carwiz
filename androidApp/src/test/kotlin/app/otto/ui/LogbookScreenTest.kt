package app.otto.ui

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.EntryName
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.entryName
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.theme.OttoTheme
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LogbookScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<EntryName>()
    private var shared = 0
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(2, Instant.parse("2026-12-13T09:00:00Z")), null, EntrySource.Call)
    private val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(LocalDate.parse("2026-11-02")), Miles(63_000), EntrySource.App)

    private fun show(car: SavedCar, units: Units = Units.UsCustomary) = compose.setContent {
        OttoTheme { LogbookScreen(car, units, onLog = {}, onOpen = { opened += it }, onShare = { shared++ }, onBack = {}) }
    }

    private fun logged(vararg entries: ServiceEntry) = car("GTI").copy(maintenance = MaintenanceLog(entries.toList()))

    private fun clear(end: ClearEnd) = CodeClear(Instant.parse("2026-10-05T12:00:00Z"), listOf(checkNotNull(DtcCode.parse("P0420"))), end, null)

    private fun top(text: String): Float = compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    private fun inCalifornia(check: () -> Unit) {
        val phoneZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
        try {
            check()
        } finally {
            TimeZone.setDefault(phoneZone)
        }
    }

    @Test
    fun theTitleNamesTheCarAndCountsTheEntries() {
        show(logged(oil, tires))
        compose.onNodeWithText("Logbook").assertExists()
        compose.onNodeWithText("GTI · 2 entries").assertExists()
        compose.onNodeWithText("Add entry").assertExists()
        compose.onNodeWithText("Scans add codes automatically.").assertExists()
    }

    @Test
    fun oneEntryIsCountedAlone() {
        show(logged(oil))
        compose.onNodeWithText("GTI · 1 entry").assertExists()
    }

    @Test
    fun codesThatAScanFoundCountAsEntries() {
        show(car("GTI", reads(stored = codes("P0420"))))
        compose.onNodeWithText("GTI · 1 entry").assertExists()
    }

    @Test
    fun anEmptyLogbookSaysHowEntriesGetThereAndHasNoFilters() {
        show(car("GTI"))
        compose.onNodeWithText("GTI").assertExists()
        compose.onNodeWithText("No entries yet. Add one here or on a call.").assertExists()
        compose.onNodeWithText("Service").assertDoesNotExist()
    }

    @Test
    fun theTableHeadsDateMilesAndWhatWithNoCostWhenNoEntryHasOne() {
        show(logged(oil))
        listOf("Date", "Mileage", "Description").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNodeWithText("Cost").assertDoesNotExist()
    }

    @Test
    fun theCostColumnShowsWhenAnEntryHasACost() {
        show(logged(oil, belt.copy(details = EntryDetails(cost = Money.ofCents(14_800)))))
        compose.onNodeWithText("Cost").assertExists()
        compose.onNodeWithText("$148").assertExists()
    }

    @Test
    fun eachEntryShowsItsDateMileageAndWorkNewestFirst() {
        show(logged(oil, tires, belt))
        compose.onNodeWithText("Oil change").assertExists()
        compose.onNodeWithText("61,500").assertExists()
        compose.onNodeWithText("Replaced the serpentine belt").assertExists()
        assertTrue(top("About Oct") < top("Sep 1"))
        assertTrue(top("Nov 2") < top("About Oct"))
    }

    @Test
    fun tappingAnEntryOpensItByItsName() {
        show(logged(oil, belt))
        compose.onNode(hasClickAction() and hasText("Replaced the serpentine belt", substring = true)).performClick()
        compose.onNode(hasClickAction() and hasText("Oil change", substring = true)).performClick()
        assertEquals(listOf(belt.entryName, oil.entryName), opened)
    }

    @Test
    fun codesAScanFoundAreWrittenInWithACodeTagAndOpenNothing() {
        show(logged(oil).copy(scans = listOf(Scan(Instant.parse("2026-09-28T12:00:00Z"), reads(stored = codes("P0420", "P0171"))))))
        compose.onNodeWithText("Code").assertExists()
        compose.onNodeWithText("P0420, P0171").assertExists()
        compose.onNode(hasText("P0420, P0171")).assertHasNoClickAction()
    }

    @Test
    fun aCodeClearShowsTheClearedCodesAndOpensNothing() {
        show(logged(oil).copy(clears = listOf(clear(ClearEnd.Cleared))))
        compose.onNodeWithText("Clear").assertExists()
        compose.onNodeWithText("P0420").assertExists()
        compose.onNode(hasText("P0420")).assertHasNoClickAction()
        compose.onNode(hasText("Oil change", substring = true)).assertHasClickAction()
    }

    @Test
    fun aClearThatWasNotConfirmedSaysSo() {
        show(logged(oil).copy(clears = listOf(clear(ClearEnd.Unconfirmed))))
        compose.onNodeWithText("Not confirmed").assertExists()
    }

    @Test
    fun theFiltersShowServiceEntriesOrCodeRows() {
        show(logged(oil).copy(clears = listOf(clear(ClearEnd.Cleared))))
        compose.onNodeWithText("Service").performClick()
        compose.onNodeWithText("Oil change").assertExists()
        compose.onNodeWithText("P0420").assertDoesNotExist()
        compose.onNodeWithText("Codes").performClick()
        compose.onNodeWithText("Oil change").assertDoesNotExist()
        compose.onNodeWithText("P0420").assertExists()
        compose.onNodeWithText("All").performClick()
        compose.onNodeWithText("Oil change").assertExists()
    }

    @Test
    fun aFilterWithNothingToShowSaysSo() {
        show(logged(oil))
        compose.onNodeWithText("Codes").performClick()
        compose.onNodeWithText("No codes yet. Scans add them automatically.").assertExists()
    }

    @Test
    fun aLogbookThatReachesAnEarlierYearHeadsEachYear() {
        show(logged(oil.copy(done = DoneWhen.On(LocalDate.parse("2024-03-03")))))
        compose.onNodeWithText("2024").assertExists()
    }

    @Test
    fun thisMonthToldOnTheLastEveningOfAMonthInCaliforniaIsThePhonesMonth() {
        val lastEveningOfNovemberInCalifornia = Instant.parse("2026-12-01T04:00:00Z")
        val brakes = ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.About(0, lastEveningOfNovemberInCalifornia), null, EntrySource.Call)
        inCalifornia {
            show(logged(brakes))
            compose.onNodeWithText("About Nov").assertExists()
        }
    }

    @Test
    fun aDayTheUserGaveStaysThatDayInCalifornia() {
        inCalifornia {
            show(logged(oil))
            compose.onNodeWithText("Sep 1").assertExists()
        }
    }

    @Test
    fun aMetricPhoneShowsTheMileageInKilometres() {
        show(logged(oil), Units.Metric)
        compose.onNodeWithText("Mileage").assertExists()
        compose.onNodeWithText("98,975").assertExists()
    }

    @Test
    fun theShareButtonOpensShareHistory() {
        show(logged(oil))
        compose.onNodeWithContentDescription("Share car history").performClick()
        assertEquals(1, shared)
    }
}
