package app.otto.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.otto.garage.MaintenanceLog
import app.otto.garage.entryName
import app.otto.model.Fuel
import app.otto.model.Engine
import app.otto.model.CarDetails
import app.otto.garage.VinDecode
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceItem
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarPageRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt")), DoneWhen.On(LocalDate.parse("2026-11-02")), null, EntrySource.App)
    private val gti = car("GTI").copy(maintenance = MaintenanceLog(listOf(belt)))
    private val deleted = mutableListOf<ServiceEntry>()
    private val intervals = mutableListOf<Map<ServiceItem, ServiceInterval>>()
    private var route by mutableStateOf<Route>(Route.Maintenance(gti.id))

    private fun show(start: Route.CarPage) {
        route = start
        compose.setContent {
            OttoTheme {
                (route as? Route.CarPage)?.let { page ->
                    CarPageRoute(page, gti, Units.UsCustomary, synced = false, LogbookActions(onLog = {}, onEdit = { _, _ -> }, onDelete = { deleted += it }, onIntervals = { intervals += it }, onOdometer = {}), noGiving, onGo = { route = it })
                }
            }
        }
    }

    @Test
    fun maintenanceOpensTheLogbookWhichOpensAnEntry() {
        show(Route.Maintenance(gti.id))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Logbook"))
        compose.onNodeWithText("Logbook").performClick()
        assertEquals(Route.Logbook(gti.id), route)
        compose.onNodeWithText("New belt").performClick()
        assertEquals(Route.LogbookEntry(gti.id, belt.entryName), route)
    }

    @Test
    fun backGoesFromAnEntryToTheLogbookThenMaintenanceThenTheCar() {
        show(Route.LogbookEntry(gti.id, belt.entryName))
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(Route.Logbook(gti.id), route)
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(Route.Maintenance(gti.id), route)
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(Route.Car(gti.id), route)
    }

    @Test
    fun deletingAnEntryReturnsToTheLogbook() {
        show(Route.LogbookEntry(gti.id, belt.entryName))
        compose.onNodeWithText("Delete entry").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf(belt), deleted)
        assertEquals(Route.Logbook(gti.id), route)
    }

    @Test
    fun anEntryThatNoLongerExistsGoesBackToTheLogbook() {
        show(Route.LogbookEntry(gti.id, belt.copy(mileage = Miles(1)).entryName))
        compose.waitForIdle()
        assertEquals(Route.Logbook(gti.id), route)
    }

    @Test
    fun maintenanceOpensTheIntervalsWhichSaveAndReturnToMaintenance() {
        show(Route.Maintenance(gti.id))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Service intervals"))
        compose.onNodeWithText("Service intervals").performClick()
        assertEquals(Route.ServiceIntervals(gti.id), route)
        compose.onNodeWithText("Save intervals").performClick()
        assertEquals(listOf(ServiceItem.entries.associateWith(ServiceIntervals::of)), intervals)
        assertEquals(Route.Maintenance(gti.id), route)
    }

    @Test
    fun a3dPageRestoredOnALockedPhoneGoesBackToTheCar() {
        show(Route.Car3d(gti.id))
        compose.waitForIdle()
        assertEquals(Route.Car(gti.id), route)
    }

    @Test
    fun aWalkRestoredOnALockedPhoneGoesBackToTheCar() {
        show(Route.CarWalk(gti.id))
        compose.waitForIdle()
        assertEquals(Route.Car(gti.id), route)
    }

    @Test
    fun shareLogbookFromMaintenanceGoesBackToMaintenance() {
        show(Route.Maintenance(gti.id))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Share car history"))
        compose.onNodeWithText("Share car history").performClick()
        assertEquals(Route.ShareHistory(Route.Maintenance(gti.id)), route)
        compose.onNodeWithText("Make PDF").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(Route.Maintenance(gti.id), route)
    }

    @Test
    fun shareLogbookFromTheLogbookGoesBackToTheLogbook() {
        show(Route.Logbook(gti.id))
        compose.onNodeWithContentDescription("Share car history").performClick()
        assertEquals(Route.ShareHistory(Route.Logbook(gti.id)), route)
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(Route.Logbook(gti.id), route)
    }

    @Test
    fun repairGuidesOpenAGuideThatFitsTheCar() {
        val xj = car("XJ").copy(decode = VinDecode.Decoded(CarDetails("JEEP", "Cherokee", 1999, Engine.Combustion(4.0, 6), Fuel.Gasoline), warnings = emptySet()))
        route = Route.RepairGuides(xj.id)
        compose.setContent {
            OttoTheme {
                (route as? Route.CarPage)?.let { page ->
                    CarPageRoute(page, xj, Units.UsCustomary, synced = false, LogbookActions(onLog = {}, onEdit = { _, _ -> }, onDelete = {}, onIntervals = {}, onOdometer = {}), noGiving, onGo = { route = it })
                }
            }
        }
        compose.onNodeWithText("Crankshaft position sensor").performClick()
        assertEquals(Route.RepairGuide(xj.id, "xj-crank-position-sensor"), route)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Steps"))
    }
}
