package app.otto.ui

import androidx.compose.runtime.saveable.SaverScope
import app.otto.model.CarId
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RouteTest {
    private val scope = SaverScope { true }

    @Test
    fun everyRouteSurvivesBeingSaved() {
        listOf(
            Route.Home, Route.Garage, Route.AddCar(), Route.AddCar(Route.Home), Route.Adapter, Route.Settings, Route.Notices, Route.Car(CarId("car:1")), Route.FreezeFrame(CarId("car:1"), DtcCode.parse("P0171")!!), Route.PastCalls, Route.Transcript(Instant.parse("2026-12-12T09:00:00.123Z")),
            Route.Maintenance(CarId("car:1")), Route.Logbook(CarId("car:1")), Route.LogbookEntry(CarId("car:1"), 12), Route.ServiceIntervals(CarId("car:1")), Route.DriveHistory(CarId("drive-history:car")), Route.Codes(CarId("codes:car")),
            Route.RepairGuides(CarId("car:1")), Route.RepairGuide(CarId("car:1"), "n52-drive-belt"),
            Route.ShareLogbook(Route.Maintenance(CarId("car:1"))), Route.ShareLogbook(Route.Logbook(CarId("logbook:car"))),
            Route.LiveData(CarId("from-home:car"), CameFrom.Home), Route.DriveHistory(CarId("car:1"), CameFrom.Home), Route.Maintenance(CarId("car:1"), CameFrom.Home),
            Route.Logbook(CarId("car:1"), CameFrom.Home), Route.LogbookEntry(CarId("car:1"), 4, CameFrom.Home), Route.ServiceIntervals(CarId("car:1"), CameFrom.Home),
            Route.ShareLogbook(Route.Logbook(CarId("car:1"), CameFrom.Home)),
        ).forEach { route ->
            val saved = with(Route.Saver) { scope.save(route) }!!
            assertEquals(route, Route.Saver.restore(saved))
        }
    }

    @Test
    fun backLeadsHomeExceptFromAddCarPastCallsATranscriptAFreezeFrameAndDriveHistory() {
        assertEquals(null, Route.Home.back)
        assertEquals(Route.Home, Route.Car(CarId("a")).back)
        assertEquals(Route.Home, Route.Garage.back)
        assertEquals(Route.Home, Route.Settings.back)
        assertEquals(Route.Home, Route.Adapter.back)
        assertEquals(Route.Garage, Route.AddCar().back)
        assertEquals(Route.Home, Route.AddCar(Route.Home).back)
        assertEquals(Route.Settings, Route.PastCalls.back)
        assertEquals(Route.Settings, Route.Notices.back)
        assertEquals(Route.PastCalls, Route.Transcript(Instant.parse("2026-12-12T09:00:00Z")).back)
        assertEquals(Route.Car(CarId("a")), Route.DriveHistory(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.LiveData(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.Codes(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.FreezeFrame(CarId("a"), DtcCode.parse("P0171")!!).back)
    }

    @Test
    fun backGoesFromAnEntryToTheLogbookToMaintenanceToTheCar() {
        val car = CarId("a")
        assertEquals(Route.Logbook(car), Route.LogbookEntry(car, 3).back)
        assertEquals(Route.Maintenance(car), Route.Logbook(car).back)
        assertEquals(Route.Car(car), Route.Maintenance(car).back)
        assertEquals(Route.Maintenance(car), Route.ServiceIntervals(car).back)
    }

    @Test
    fun theCarsPagesOpenedFromHomeLeadBackHomeThroughMaintenance() {
        val car = CarId("a")
        assertEquals(Route.Home, Route.LiveData(car, CameFrom.Home).back)
        assertEquals(Route.Home, Route.DriveHistory(car, CameFrom.Home).back)
        assertEquals(Route.Home, Route.Maintenance(car, CameFrom.Home).back)
        assertEquals(Route.Maintenance(car, CameFrom.Home), Route.Logbook(car, CameFrom.Home).back)
        assertEquals(Route.Logbook(car, CameFrom.Home), Route.LogbookEntry(car, 3, CameFrom.Home).back)
        assertEquals(Route.Maintenance(car, CameFrom.Home), Route.ServiceIntervals(car, CameFrom.Home).back)
    }

    @Test
    fun shareLogbookGoesBackWhereItCameFrom() {
        val car = CarId("a")
        assertEquals(Route.Maintenance(car), Route.ShareLogbook(Route.Maintenance(car)).back)
        assertEquals(Route.Logbook(car), Route.ShareLogbook(Route.Logbook(car)).back)
        assertEquals(car, Route.ShareLogbook(Route.Logbook(car)).car)
    }
}
