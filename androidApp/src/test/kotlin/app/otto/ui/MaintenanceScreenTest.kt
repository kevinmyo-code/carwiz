package app.otto.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import app.otto.garage.MaintenanceLog
import app.otto.garage.SavedCar
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.DistanceCount
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MaintenanceScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()
    private val today = Clock.System.todayIn(TimeZone.UTC)

    private fun done(item: ServiceItem, daysAgo: Int) = ServiceEntry(ServiceWork.Listed(item), DoneWhen.On(today.minus(DatePeriod(days = daysAgo))), null, EntrySource.App)

    private fun show(car: SavedCar) = compose.setContent {
        OttoTheme {
            MaintenanceScreen(
                car = car,
                units = Units.UsCustomary,
                onLog = { taps += "log ${workWords(it.entry.work)} on ${(it.entry.done as DoneWhen.On).day} at ${it.entry.mileage?.value} by ${it.entry.source}" },
                onOdometer = { taps += "odometer ${it.value}" },
                onOpenLogbook = { taps += "logbook" },
                onOpenIntervals = { taps += "intervals" },
                onOpenShare = { taps += "share" },
                onBack = { taps += "back" },
            )
        }
    }

    private val phoneToday = Clock.System.todayIn(TimeZone.currentSystemDefault())

    private fun workWords(work: ServiceWork): String = when (work) {
        is ServiceWork.Listed -> "listed ${work.item}"
        is ServiceWork.Described -> work.text
    }

    private fun tickBox(row: String): SemanticsNodeInteraction {
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Mark $row done"))
        return compose.onNodeWithContentDescription("Mark $row done")
    }

    private fun find(text: String, substring: Boolean = false) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = substring))
        compose.onAllNodesWithText(text, substring = substring).onFirst().assertExists()
    }

    private fun logged(vararg entries: ServiceEntry) = car("GTI").copy(maintenance = MaintenanceLog(entries.toList()))

    @Test
    fun aCarWithNoRecordsSaysSoAndListsEveryItemWithNoRecordYet() {
        show(car("GTI"))
        compose.onNodeWithText("Maintenance").assertExists()
        compose.onNodeWithText("GTI").assertExists()
        compose.onNodeWithText("No records yet").assertExists()
        compose.onNodeWithText("Next:", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Unknown. Scan the car or add it here.").assertExists()
        find("Brake pad check")
        assertEquals(3, compose.onAllNodesWithText("No record yet").fetchSemanticsNodes().size)
        find("No entries yet")
    }

    @Test
    fun anEntryInTheUsersOwnWordsIsNoRecordOfAListedItem() {
        val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(today), null, EntrySource.App)
        show(logged(belt))
        compose.onNodeWithText("No records yet").assertExists()
        find("1 entry")
    }

    @Test
    fun anOverdueItemLeavesOutTheZeroDuePartAndIsNext() {
        show(logged(done(ServiceItem.OilChange, daysAgo = 200)))
        compose.onNodeWithText("1 overdue").assertExists()
        compose.onNodeWithText("Next: Oil change. Overdue by about", substring = true).assertExists()
    }

    @Test
    fun overdueAndDueItemsAreCountedTogether() {
        show(logged(done(ServiceItem.OilChange, daysAgo = 200), done(ServiceItem.TireRotation, daysAgo = 165)))
        compose.onNodeWithText("1 overdue, 1 due").assertExists()
        find("2 entries")
    }

    @Test
    fun aDueItemAloneIsDue() {
        show(logged(done(ServiceItem.TireRotation, daysAgo = 165)))
        compose.onNodeWithText("1 due").assertExists()
        compose.onNodeWithText("Next: Tire rotation. Due in about", substring = true).assertExists()
    }

    @Test
    fun recentWorkIsNothingDueAndStillNamesTheNextItem() {
        show(logged(done(ServiceItem.OilChange, daysAgo = 10), done(ServiceItem.BrakePads, daysAgo = 10)))
        compose.onNodeWithText("Nothing due").assertExists()
        compose.onNodeWithText("Next: Oil change. Due in about 6 months").assertExists()
    }

    @Test
    fun theOdometerSaysWhereItCameFrom() {
        show(car("GTI").drivenTo(93_342))
        compose.onNodeWithText("93,342 mi").assertExists()
        compose.onNodeWithText("From the car, ", substring = true).assertExists()
    }

    @Test
    fun anEstimatedMileageSaysSoAndTheSheetShowsTheLastTypedOne() {
        val now = Clock.System.now()
        val driven = OdometerReadings.of(OdometerReading(Miles(93_000), now - 5.days, OdometerSource.Told))
            .counting(DistanceCount(1_000, now - 5.days))
            .counting(DistanceCount(1_322, now))
        show(car("GTI").copy(odometers = driven))
        compose.onNodeWithText("About 93,200 mi").assertExists()
        compose.onNodeWithText("Estimated, ", substring = true).assertExists()
        compose.onNodeWithText("Your last mileage plus the driving Otto knows of. It can run low.").assertExists()
        compose.onNodeWithText("Update").performClick()
        compose.onNodeWithText("Last reading: 93,000 mi, from you").assertExists()
    }

    @Test
    fun aScannedCarThatDoesNotReportItsOdometerSaysSo() {
        show(car("GTI", reads()))
        compose.onNodeWithText("This car doesn't report its odometer.").assertExists()
        compose.onNodeWithText("Add odometer").assertExists()
        compose.onNodeWithText("Unknown", substring = true).assertDoesNotExist()
    }

    @Test
    fun anOdometerTypedByHandIsSavedInMiles() {
        show(car("GTI"))
        compose.onNodeWithText("Add odometer").performClick()
        compose.onNodeWithText("Used to work out when service is due.").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText("Odometer")).performTextReplacement("61,250")
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("odometer 61250"), taps)
    }

    @Test
    fun aReadingFarBelowTheLastOneWarnsButStillSaves() {
        show(car("GTI").drivenTo(93_342))
        compose.onNodeWithText("Update").performClick()
        compose.onNodeWithText("Last reading: 93,342 mi, from the car").assertExists()
        compose.onNode(hasSetTextAction() and hasText("Odometer")).performTextReplacement("9334")
        compose.onNodeWithText("Far below the last reading. Check it, then save.").assertExists()
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("odometer 9334"), taps)
    }

    @Test
    fun anOldReadingAsksWhetherItIsStillRight() {
        val old = OdometerReading(Miles(93_342), Clock.System.now() - 40.days, OdometerSource.Told)
        show(car("GTI").copy(odometers = OdometerReadings.of(old)))
        compose.onNodeWithText("Still 93,342 mi?").assertExists()
        compose.onNodeWithText("Update").performClick()
        compose.onNodeWithText("Used to work out when service is due.").assertExists()
    }

    @Test
    fun aLogbookEntryIsAddedByHand() {
        show(car("GTI"))
        find("Add entry")
        compose.onNodeWithText("Add entry").performClick()
        compose.onNodeWithText("New entry").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText("Work done")).performTextReplacement(" Replaced the serpentine belt ")
        compose.onNode(hasSetTextAction() and hasText("Mileage")).performTextReplacement("63,000")
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("log Replaced the serpentine belt on $phoneToday at 63000 by App"), taps)
    }

    @Test
    fun anEntryFarAboveTheLastMileageWarnsButStillSaves() {
        show(car("GTI").drivenTo(97_182))
        find("Add entry")
        compose.onNodeWithText("Add entry").performClick()
        compose.onNode(hasSetTextAction() and hasText("Work done")).performTextReplacement("Oil change")
        compose.onNode(hasSetTextAction() and hasText("Mileage")).performTextReplacement("990,000")
        compose.onNodeWithText("Too far above the last reading. Check it, then save.").assertExists()
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf("log Oil change on $phoneToday at 990000 by App"), taps)
    }

    @Test
    fun tickingAnUpcomingServiceLogsThatItemTodayAtTheOdometer() {
        show(logged(done(ServiceItem.OilChange, daysAgo = 200)).drivenTo(93_342))
        tickBox("Oil change").assertIsOff().performClick()
        compose.onNodeWithContentDescription("Mark Oil change done").assertIsOn()
        compose.onNodeWithText("Log").assertExists()
        compose.onNode(hasSetTextAction() and hasText("Work done")).assertDoesNotExist()
        compose.onNode(hasSetTextAction() and hasText("93342")).assertExists()
        compose.onNodeWithText("Log").performClick()
        assertEquals(listOf("log listed OilChange on $phoneToday at 93342 by App"), taps)
    }

    @Test
    fun withNoOdometerATickedServiceStartsWithNoMileage() {
        show(car("GTI"))
        tickBox("Brake pad check").performClick()
        compose.onNodeWithText("Log").performClick()
        assertEquals(listOf("log listed BrakePads on $phoneToday at null by App"), taps)
    }

    @Test
    fun cancellingATickedServiceUnticksItAndLogsNothing() {
        show(car("GTI"))
        tickBox("Oil change").performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Log").assertDoesNotExist()
        tickBox("Oil change").assertIsOff()
        assertEquals(emptyList(), taps)
    }

    @Test
    fun theLogbookRowOpensTheLogbook() {
        show(car("GTI"))
        find("Logbook")
        compose.onNodeWithText("Logbook").performClick()
        assertEquals(listOf("logbook"), taps)
    }

    @Test
    fun theServiceIntervalsRowOpensTheIntervals() {
        show(car("GTI"))
        find("Service intervals")
        compose.onNodeWithText("Service intervals").performClick()
        assertEquals(listOf("intervals"), taps)
    }

    @Test
    fun theShareHistoryRowOpensShareHistory() {
        show(car("GTI"))
        find("Share car history")
        compose.onNodeWithText("A report for a buyer").assertExists()
        compose.onNodeWithText("Share car history").performClick()
        assertEquals(listOf("share"), taps)
    }
}
