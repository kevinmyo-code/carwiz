package app.otto.ui

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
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

    private val opened = mutableListOf<Int>()
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(2, Instant.parse("2026-12-13T09:00:00Z")), null, EntrySource.Call)
    private val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(LocalDate.parse("2026-11-02")), Miles(63_000), EntrySource.App)

    private fun show(car: SavedCar, units: Units = Units.UsCustomary) = compose.setContent {
        OttoTheme { LogbookScreen(car, units, onLog = {}, onOpen = { opened += it }, onBack = {}) }
    }

    private fun logged(vararg entries: ServiceEntry) = car("GTI").copy(maintenance = MaintenanceLog(entries.toList()))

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
    fun theTitleNamesTheCarAndCountsTheEntriesNewestFirst() {
        show(logged(oil, tires))
        compose.onNodeWithText("Logbook").assertExists()
        compose.onNodeWithText("GTI").assertExists()
        compose.onNodeWithText("2 entries, newest first").assertExists()
        compose.onNodeWithText("Add a logbook entry").assertExists()
    }

    @Test
    fun oneEntryIsCountedAlone() {
        show(logged(oil))
        compose.onNodeWithText("1 entry").assertExists()
    }

    @Test
    fun anEmptyLogbookSaysHowEntriesGetThere() {
        show(car("GTI"))
        compose.onNodeWithText("No entries yet. Add one here, or tell Otto on a call when a service is done.").assertExists()
    }

    @Test
    fun eachEntryShowsItsDateWorkAndMileageNewestFirst() {
        show(logged(oil, tires, belt))
        compose.onNodeWithText("Oil change").assertExists()
        compose.onNodeWithText("Sep 1, 2026").assertExists()
        compose.onNodeWithText("61,500 mi").assertExists()
        compose.onNodeWithText("Replaced the serpentine belt").assertExists()
        assertTrue(top("About Oct 2026") < top("Sep 1, 2026"))
        assertTrue(top("Nov 2, 2026") < top("About Oct 2026"))
    }

    @Test
    fun tappingAnEntryOpensItByItsPlaceInTheLog() {
        show(logged(oil, belt))
        compose.onNode(hasClickAction() and hasText("Replaced the serpentine belt", substring = true)).performClick()
        compose.onNode(hasClickAction() and hasText("Oil change", substring = true)).performClick()
        assertEquals(listOf(1, 0), opened)
    }

    @Test
    fun aCodeClearIsListedButOpensNothing() {
        val clear = CodeClear(Instant.parse("2026-10-05T12:00:00Z"), listOf(checkNotNull(DtcCode.parse("P0420"))), ClearEnd.Cleared, null)
        show(logged(oil).copy(clears = listOf(clear)))
        compose.onNodeWithText("Codes cleared").assertExists()
        compose.onNode(hasText("Codes cleared")).assertHasNoClickAction()
        compose.onNode(hasText("Oil change", substring = true)).assertHasClickAction()
    }

    @Test
    fun thisMonthToldOnTheLastEveningOfAMonthInCaliforniaIsThePhonesMonth() {
        val lastEveningOfNovemberInCalifornia = Instant.parse("2026-12-01T04:00:00Z")
        val brakes = ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.About(0, lastEveningOfNovemberInCalifornia), null, EntrySource.Call)
        inCalifornia {
            show(logged(brakes))
            compose.onNodeWithText("About Nov 2026").assertExists()
        }
    }

    @Test
    fun aDayTheUserGaveStaysThatDayInCalifornia() {
        inCalifornia {
            show(logged(oil))
            compose.onNodeWithText("Sep 1, 2026").assertExists()
        }
    }

    @Test
    fun aMetricPhoneShowsTheMileageInKilometres() {
        show(logged(oil), Units.Metric)
        compose.onNodeWithText("98,975 km").assertExists()
    }
}
