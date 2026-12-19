package app.otto.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.LogbookRow
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MaintenanceSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(2, Instant.parse("2026-12-13T09:00:00Z")), null, EntrySource.Call)

    private fun show(car: SavedCar, units: Units = Units.UsCustomary) = compose.setContent {
        OttoTheme {
            CarDashboard(
                car = car,
                photo = null,
                photoActions = CarPhotoActions({}, {}, {}),
                units = units,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                callLive = false,
                onBack = {},
                onSwitch = {},
                onRename = {},
                onLog = {},
                onCall = {},
                onLiveData = {},
                onDriveHistory = {},
                onOpenCode = {},
            )
        }
    }

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun inCalifornia(check: () -> Unit) {
        val phoneZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
        try {
            check()
        } finally {
            TimeZone.setDefault(phoneZone)
        }
    }

    private fun top(text: String): Float = compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    @Test
    fun theCarScreenListsEachLogEntryWithItsDateAndMileage() {
        show(car("GTI").copy(maintenance = MaintenanceLog(listOf(oil))))
        scrollTo("Maintenance")
        scrollTo("Oil change")
        scrollTo("Sep 1, 2026")
        scrollTo("61,500 mi")
    }

    @Test
    fun anEntryInTheUsersOwnWordsIsListedByThoseWords() {
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(LocalDate.parse("2026-11-02")), Miles(63_000), EntrySource.App)
        compose.setContent { OttoTheme { MaintenanceSection(listOf(LogbookRow.Service(belt)), emptyList(), Units.UsCustomary, onAdd = {}) } }
        compose.onNodeWithText("Replaced the serpentine belt").assertExists()
        compose.onNodeWithText("63,000 mi").assertExists()
    }

    @Test
    fun theNewestWorkIsListedFirstAndARoughTimeSaysAbout() {
        show(car("GTI").copy(maintenance = MaintenanceLog(listOf(oil, tires))))
        scrollTo("About Oct 2026")
        scrollTo("Sep 1, 2026")
        assertTrue(top("About Oct 2026") < top("Sep 1, 2026"))
    }

    @Test
    fun thisMonthToldOnTheLastEveningOfAMonthInCaliforniaIsThePhonesMonth() {
        val lastEveningOfNovemberInCalifornia = Instant.parse("2026-12-01T04:00:00Z")
        val brakes = ServiceEntry(ServiceWork.Listed(ServiceItem.BrakePads), DoneWhen.About(0, lastEveningOfNovemberInCalifornia), null, EntrySource.Call)
        inCalifornia {
            show(car("GTI").copy(maintenance = MaintenanceLog(listOf(brakes))))
            scrollTo("About Nov 2026")
        }
    }

    @Test
    fun aDayTheUserGaveStaysThatDayInCalifornia() {
        inCalifornia {
            show(car("GTI").copy(maintenance = MaintenanceLog(listOf(oil))))
            scrollTo("Sep 1, 2026")
        }
    }

    @Test
    fun aMetricPhoneShowsTheMileageInKilometres() {
        show(car("GTI").copy(maintenance = MaintenanceLog(listOf(oil))), Units.Metric)
        scrollTo("98,975 km")
    }

    @Test
    fun aCarWithNoEntriesSaysHowEntriesGetThere() {
        show(car("GTI"))
        scrollTo("No entries yet. Tell Otto on a call when a service is done, and it lands here.")
        compose.onNodeWithText("Due in about", substring = true).assertDoesNotExist()
    }

    @Test
    fun eachLoggedItemGetsADueLineAndOnlyAnOverdueOrDueItemGetsAChip() {
        val due = listOf(
            ServiceDue.Overdue(ServiceItem.OilChange, Miles(200), daysOver = 48),
            ServiceDue.DueSoon(ServiceItem.TireRotation, milesLeft = null, daysLeft = 13),
            ServiceDue.NotDue(ServiceItem.BrakePads, Miles(15_000), daysLeft = 365),
        )
        compose.setContent { OttoTheme { MaintenanceSection(listOf(LogbookRow.Service(oil)), due, Units.UsCustomary, onAdd = {}) } }
        compose.onNodeWithText("Overdue by about 200 mi and 48 days").assertExists()
        compose.onNodeWithText("Overdue").assertExists()
        compose.onNodeWithText("Due in about 13 days").assertExists()
        compose.onNodeWithText("Due").assertExists()
        compose.onNodeWithText("Brake pad check").assertExists()
        compose.onNodeWithText("Due in about 15,000 mi or 12 months").assertExists()
        assertTrue(top("Brake pad check") < top("Sep 1, 2026"))
    }

    @Test
    fun anItemWithNoHistoryGetsNoDueLine() {
        compose.setContent { OttoTheme { MaintenanceSection(emptyList(), ServiceItem.entries.map(ServiceDue::NoHistory), Units.UsCustomary, onAdd = {}) } }
        compose.onNodeWithText("Oil change").assertDoesNotExist()
    }

    @Test
    fun theCarScreenShowsAnOilChangeOverSixMonthsOldAsOverdue() {
        val old = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(7, Clock.System.now()), null, EntrySource.Call)
        show(car("GTI").copy(maintenance = MaintenanceLog(listOf(old))))
        scrollTo("Overdue")
    }
}
