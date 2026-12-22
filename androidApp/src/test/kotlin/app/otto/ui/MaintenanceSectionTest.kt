package app.otto.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MaintenanceSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)

    private fun show(car: SavedCar) = compose.setContent {
        OttoTheme {
            CarDashboard(
                car = car,
                picked = true,
                openIssues = emptyList(),
                photo = null,
                photoActions = CarPhotoActions({}, {}, {}, {}),
                units = Units.UsCustomary,
                scan = ScanState.Idle,
                scanActions = ScanActions({}, {}, {}, {}, {}),
                callLive = false,
                onBack = {},
                onSwitch = {},
                onRename = {},
                vinActions = noVinTyped,
                sheetActions = noSheetGiven,
                onMaintenance = {},
                onCall = {},
                onAsk = {},
                onRepairAnswer = { _, _ -> },
                onLiveData = {},
                onCodes = {},
                onHealthHistory = {},
                onShareScan = {},
                onDriveHistory = {},
                onGuides = {},
                onCheck = {},
                onEditDetails = {},
                onOpenCode = {},
            )
        }
    }

    private fun section(car: SavedCar, due: List<ServiceDue>) =
        compose.setContent { OttoTheme { MaintenanceSection(car, due, Units.UsCustomary, onOpen = {}) } }

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun top(text: String): Float = compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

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
        section(car("GTI").copy(maintenance = MaintenanceLog(listOf(oil))), due)
        compose.onNodeWithText("Overdue by about 200 mi and 48 days").assertExists()
        compose.onNodeWithText("Overdue").assertExists()
        compose.onNodeWithText("Due in about 13 days").assertExists()
        compose.onNodeWithText("Due").assertExists()
        compose.onNodeWithText("Brake pad check").assertExists()
        compose.onNodeWithText("Due in about 15,000 mi or 12 months").assertExists()
        assertTrue(top("Overdue by about 200 mi and 48 days") < top("Due in about 13 days"))
        assertTrue(top("Due in about 13 days") < top("Due in about 15,000 mi or 12 months"))
    }

    @Test
    fun anItemWithNoHistoryGetsNoDueRow() {
        section(car("GTI"), ServiceItem.entries.map(ServiceDue::NoHistory))
        compose.onNodeWithText("Oil change").assertDoesNotExist()
        compose.onNodeWithText("No record yet").assertDoesNotExist()
    }

    @Test
    fun theBlockShowsAtMostThreeDueRowsMostUrgentFirst() {
        val due = listOf(
            ServiceDue.NotDue(ServiceItem.BrakePads, Miles(15_000), daysLeft = 365),
            ServiceDue.NotDue(ServiceItem.TireRotation, null, daysLeft = 90),
            ServiceDue.Overdue(ServiceItem.OilChange, null, daysOver = 3),
            ServiceDue.DueSoon(ServiceItem.TireRotation, null, daysLeft = 20),
        )
        section(car("GTI").copy(maintenance = MaintenanceLog(listOf(oil))), due)
        compose.onNodeWithText("Due in about 15,000 mi or 12 months").assertDoesNotExist()
        assertTrue(top("Overdue by about 3 days") < top("Due in about 20 days"))
        assertTrue(top("Due in about 20 days") < top("Due in about 3 months"))
        assertTrue(top("Due in about 3 months") < top("Maintenance and logbook"))
    }

    @Test
    fun theLogbookRowSaysWhereTheOdometerCameFrom() {
        section(car("GTI").drivenTo(93_342), emptyList())
        compose.onNodeWithText("93,342 mi, from the car").assertExists()
    }

    @Test
    fun theLogbookRowSaysTheUserToldOttoTheOdometer() {
        val told = OdometerReadings.of(OdometerReading(Miles(93_342), Clock.System.now(), OdometerSource.Told))
        section(car("GTI").copy(odometers = told), emptyList())
        compose.onNodeWithText("93,342 mi, you told Otto").assertExists()
    }

    @Test
    fun theLogbookRowSaysWhenTheOdometerIsNotKnown() {
        var opened = false
        compose.setContent { OttoTheme { MaintenanceSection(car("GTI"), emptyList(), Units.UsCustomary, onOpen = { opened = true }) } }
        compose.onNodeWithText("Odometer not known yet").assertExists()
        compose.onNodeWithText("Maintenance and logbook").performClick()
        assertTrue(opened)
    }

    @Test
    fun theCarScreenShowsAnOilChangeOverSixMonthsOldAsOverdue() {
        val old = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(7, Clock.System.now()), null, EntrySource.Call)
        show(car("GTI").copy(maintenance = MaintenanceLog(listOf(old))))
        scrollTo("Overdue")
    }
}
