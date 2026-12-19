package app.otto.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.MaintenanceLog
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.DtcCode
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
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.About(7, Clock.System.now()), Miles(86_120), EntrySource.Call)
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(today.minus(DatePeriod(days = 165))), Miles(89_400), EntrySource.App)
    private val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(today.minus(DatePeriod(days = 40))), Miles(92_870), EntrySource.App)
    private val clear = CodeClear(Clock.System.now() - 20.days, listOf(checkNotNull(DtcCode.parse("P0420"))), ClearEnd.Cleared, Miles(93_010))
    private val dailyDriver = car("Daily driver").drivenTo(93_342).copy(maintenance = MaintenanceLog(listOf(oil, tires, belt)), clears = listOf(clear))

    private val page = Modifier.fillMaxSize()

    private fun shot(name: String, dark: Boolean, screen: @Composable () -> Unit): Bitmap {
        compose.setContent {
            OttoTheme(dark) {
                CompositionLocalProvider(LocalReducedMotion provides true) { screen() }
            }
        }
        return compose.activity.screen(name)
    }

    private fun sheetShot(name: String, dark: Boolean, opener: String, screen: @Composable () -> Unit): Bitmap {
        shot(name, dark, screen)
        compose.onNodeWithText(opener).performClick()
        compose.waitForIdle()
        return compose.activity.screenWithSheet(name)
    }

    @Composable
    private fun Maintenance() =
        MaintenanceScreen(dailyDriver, Units.UsCustomary, onLog = {}, onOpenLogbook = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

    @Composable
    private fun Logbook() = LogbookScreen(dailyDriver, Units.UsCustomary, onLog = {}, onOpen = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

    @Composable
    private fun Entry() =
        LogbookEntryScreen(dailyDriver.name, belt, Units.UsCustomary, onEdit = {}, onDelete = {}, onBack = {}, modifier = page.background(OttoTheme.colors.page))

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
        assertShowsNot(palette(dark).alert)
    }

    private fun entry(dark: Boolean) = shot("logbook-entry-${look(dark)}", dark) { Entry() }.apply {
        assertCorner(palette(dark).page)
        assertShows(palette(dark).card)
    }

    private fun editSheet(dark: Boolean) = sheetShot("logbook-entry-edit-${look(dark)}", dark, opener = "Edit entry") { Entry() }.apply {
        assertShows(palette(dark).sunk)
        assertShows(palette(dark).ink)
    }

    private fun deleteSheet(dark: Boolean) = sheetShot("logbook-entry-delete-${look(dark)}", dark, opener = "Delete entry") { Entry() }.apply {
        assertShows(palette(dark).ink)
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

    @Test fun deleteSheetInLight() { deleteSheet(dark = false) }

    @Test fun deleteSheetInDark() { deleteSheet(dark = true) }
}
