package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.MaintenanceLog
import app.otto.garage.Scan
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
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.theme.OttoColors
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-xhdpi")
class LogbookShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val now = Clock.System.now()
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(7, now), Miles(86_120), EntrySource.Call, cost(6_200))
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(today.minus(DatePeriod(days = 165))), Miles(89_400), EntrySource.App, cost(4_000))
    private val belt = ServiceEntry(
        checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")),
        DoneWhen.On(today.minus(DatePeriod(days = 40))),
        Miles(92_870),
        EntrySource.App,
        EntryDetails(Money.ofCents(14_800), DoneBy.of("Midas on Main St"), EntryNote.of("Gates belt. The old one was cracked.")),
    )
    private val misfire = Scan(now - 82.days, reads(stored = codes("P0300")).drivenKilometres(148_285.0))
    private val clear = CodeClear(now - 78.days, listOf(checkNotNull(DtcCode.parse("P0300"))), ClearEnd.Cleared, Miles(92_150))
    private val catalyst = Scan(now - 5.days, reads(stored = codes("P0420"), pending = codes("P0171")).drivenKilometres(149_680.0))
    private val dailyDriver = car("Daily driver").drivenTo(93_342)
        .copy(vin = corollaVin, scans = listOf(misfire, catalyst), maintenance = MaintenanceLog(listOf(oil, tires, belt)), clears = listOf(clear))

    private fun cost(cents: Long) = EntryDetails(cost = Money.ofCents(cents))

    private fun CarScan.drivenKilometres(kilometres: Double) = copy(odometer = Reading.Read(CarOdometer.Kilometres(kilometres)))

    private val page = Modifier.fillMaxSize()

    private fun shot(name: String, dark: Boolean, screen: @Composable () -> Unit): Bitmap {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
            }
        }
        return compose.activity.screen(name)
    }

    private fun sheetShot(name: String, dark: Boolean, opener: SemanticsMatcher, screen: @Composable () -> Unit): Bitmap {
        shot(name, dark, screen)
        compose.onNode(opener).performScrollTo().performClick()
        compose.waitForIdle()
        return compose.activity.screenWithSheet(name)
    }

    @Composable
    private fun Maintenance() =
        MaintenanceScreen(dailyDriver, Units.UsCustomary, onLog = {}, onOdometer = {}, onOpenLogbook = {}, onOpenIntervals = {}, onOpenShare = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

    @Composable
    private fun Logbook() = LogbookScreen(dailyDriver, Units.UsCustomary, onLog = {}, onOpen = {}, onShare = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

    @Composable
    private fun Entry() =
        LogbookEntryScreen(dailyDriver.name, belt, Units.UsCustomary, synced = false, onEditing = {}, onEdit = {}, onDelete = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

    @Composable
    private fun Intervals() = ServiceIntervalsScreen(dailyDriver, Units.UsCustomary, onSave = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

    @Composable
    private fun Share() = ShareHistoryScreen(dailyDriver, Units.UsCustomary, sharing = HistorySharing({ PdfOutcome.Shared }, { PdfOutcome.Shared }), onGive = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

    private fun palette(dark: Boolean) = if (dark) OttoColors.Dark else OttoColors.Light

    private fun look(dark: Boolean) = if (dark) "dark" else "light"

    private fun maintenance(dark: Boolean) = shot("maintenance-${look(dark)}", dark) { Maintenance() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).alert)
        assertShows(palette(dark).warning)
        assertShows(palette(dark).card)
    }

    private fun logbook(dark: Boolean) = shot("logbook-${look(dark)}", dark) { Logbook() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
        assertShows(palette(dark).alert)
        assertShows(palette(dark).sunk)
    }

    private fun entry(dark: Boolean) = shot("logbook-entry-${look(dark)}", dark) { Entry() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
    }

    private fun editSheet(dark: Boolean) = sheetShot("logbook-entry-edit-${look(dark)}", dark, opener = hasText("Edit entry")) { Entry() }.apply {
        assertShows(palette(dark).sunk)
        assertShows(palette(dark).ink)
    }

    private fun addSheet(dark: Boolean) = sheetShot("logbook-add-${look(dark)}", dark, opener = hasText("Add a logbook entry")) { Logbook() }.apply {
        assertShows(palette(dark).sunk)
    }

    private fun deleteSheet(dark: Boolean) = sheetShot("logbook-entry-delete-${look(dark)}", dark, opener = hasText("Delete entry")) { Entry() }.apply {
        assertShows(palette(dark).ink)
    }

    private fun tickSheet(dark: Boolean) = sheetShot("maintenance-tick-${look(dark)}", dark, opener = hasContentDescription("Mark Oil change done")) { Maintenance() }.apply {
        assertShows(palette(dark).sunk)
        assertShows(palette(dark).ink)
    }

    private fun odometerSheet(dark: Boolean) = sheetShot("odometer-${look(dark)}", dark, opener = hasText("Update")) { Maintenance() }.apply {
        assertShows(palette(dark).sunk)
        assertShows(palette(dark).ink)
    }

    private fun intervals(dark: Boolean) = shot("service-intervals-${look(dark)}", dark) { Intervals() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
        assertShows(palette(dark).sunk)
    }

    private fun share(dark: Boolean) = shot("share-history-${look(dark)}", dark) { Share() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
        assertShows(palette(dark).sunk)
        assertShows(palette(dark).paper)
        assertShows(palette(dark).paperRule)
    }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun maintenanceInLight() { maintenance(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun maintenanceInDark() { maintenance(dark = true) }

    @Test fun logbookInLight() { logbook(dark = false) }

    @Test fun logbookInDark() { logbook(dark = true) }

    @Test fun entryInLight() { entry(dark = false) }

    @Test fun entryInDark() { entry(dark = true) }

    @Test fun editSheetInLight() { editSheet(dark = false) }

    @Test fun editSheetInDark() { editSheet(dark = true) }

    @Test fun addSheetInLight() { addSheet(dark = false) }

    @Test fun addSheetInDark() { addSheet(dark = true) }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun tickSheetInLight() { tickSheet(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun tickSheetInDark() { tickSheet(dark = true) }

    @Test fun deleteSheetInLight() { deleteSheet(dark = false) }

    @Test fun deleteSheetInDark() { deleteSheet(dark = true) }

    @Test fun odometerSheetInLight() { odometerSheet(dark = false) }

    @Test fun odometerSheetInDark() { odometerSheet(dark = true) }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun intervalsInLight() { intervals(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun intervalsInDark() { intervals(dark = true) }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun shareInLight() { share(dark = false) }

    @Test @Config(qualifiers = "w360dp-h1100dp-xhdpi")
    fun shareInDark() { share(dark = true) }
}
