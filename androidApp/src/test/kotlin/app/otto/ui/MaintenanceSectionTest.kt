package app.otto.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.theme.OttoTheme
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MaintenanceSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val oil = ServiceEntry(ServiceItem.OilChange, DoneWhen.On(LocalDate.parse("2026-09-01")), Miles(61_500), EntrySource.Call)
    private val tires = ServiceEntry(ServiceItem.TireRotation, DoneWhen.About(2, Instant.parse("2026-12-13T09:00:00Z")), null, EntrySource.Call)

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
                onCall = {},
            )
        }
    }

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertExists()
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
    fun theNewestWorkIsListedFirstAndARoughTimeSaysAbout() {
        show(car("GTI").copy(maintenance = MaintenanceLog(listOf(oil, tires))))
        scrollTo("Tire rotation")
        scrollTo("About Oct 2026")
        scrollTo("Oil change")
        assertTrue(top("Tire rotation") < top("Oil change"))
    }

    @Test
    fun thisMonthToldOnTheLastEveningOfAMonthInCaliforniaIsThePhonesMonth() {
        val lastEveningOfNovemberInCalifornia = Instant.parse("2026-12-01T04:00:00Z")
        val brakes = ServiceEntry(ServiceItem.BrakePads, DoneWhen.About(0, lastEveningOfNovemberInCalifornia), null, EntrySource.Call)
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
    }
}
