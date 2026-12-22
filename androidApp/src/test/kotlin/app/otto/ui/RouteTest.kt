package app.otto.ui

import androidx.compose.runtime.saveable.SaverScope
import app.otto.garage.EntryName
import app.otto.model.CarId
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RouteTest {
    private val scope = SaverScope { true }
    private val belt = EntryName("""{"description":"New belt","source":"App"}""")

    @Test
    fun everyRouteSurvivesBeingSaved() {
        listOf(
            Route.Home, Route.Garage, Route.AddCar(), Route.AddCar(Route.Home), Route.Adapter, Route.Settings, Route.Notices, Route.Car(CarId("car:1")), Route.FreezeFrame(CarId("car:1"), DtcCode.parse("P0171")!!), Route.PastCalls, Route.Transcript(Instant.parse("2026-12-12T09:00:00.123Z")),
            Route.Maintenance(CarId("car:1")), Route.Logbook(CarId("car:1")), Route.LogbookEntry(CarId("car:1"), belt), Route.ServiceIntervals(CarId("car:1")), Route.DriveHistory(CarId("drive-history:car")), Route.Codes(CarId("codes:car")), Route.HealthHistory(CarId("health-history:car")),
            Route.RepairGuides(CarId("car:1")), Route.RepairGuide(CarId("car:1"), "n52-drive-belt"), Route.Car3d(CarId("car:1")), Route.Car3d(CarId("car-3d:car")), Route.CarWalk(CarId("car:1")), Route.TakeCar(Route.Maintenance(CarId("take-car:1"))), Route.CarWalk(CarId("car-walk:car")),
            Route.ShareHistory(Route.Maintenance(CarId("car:1"))), Route.ShareHistory(Route.Logbook(CarId("logbook:car"))), Route.ShareHistory(Route.HealthHistory(CarId("car:1"))),
            Route.ShareScan(Route.Car(CarId("codes:car"))), Route.ShareScan(Route.Codes(CarId("car:1"))),
            Route.LiveData(CarId("from-home:car"), CameFrom.Home), Route.DriveHistory(CarId("car:1"), CameFrom.Home), Route.Maintenance(CarId("car:1"), CameFrom.Home),
            Route.Logbook(CarId("car:1"), CameFrom.Home), Route.LogbookEntry(CarId("car:1"), belt, CameFrom.Home), Route.ServiceIntervals(CarId("car:1"), CameFrom.Home),
            Route.ShareHistory(Route.Logbook(CarId("car:1"), CameFrom.Home)),
            Route.GiveCar(Route.ShareHistory(Route.HealthHistory(CarId("give-car:1")))),
        ).forEach(::assertSurvivesBeingSaved)
    }

    private fun assertSurvivesBeingSaved(route: Route) = assertEquals(route, Route.Saver.restore(with(Route.Saver) { scope.save(route) }!!))

    @Test
    fun anOpenEntrySurvivesBeingSavedWhateverItsCarAndWordsHold() {
        val odd = listOf("", ":", "from-home:entry:1", """a "quoted" \\ [x, y] {"z":1}""", "two\nlines\tand a tab", "Zoë 🚙 \u2028 \u0000", "null")
        for (car in odd) for (text in odd) {
            assertSurvivesBeingSaved(Route.LogbookEntry(CarId(car), EntryName(text), CameFrom.Home))
            assertSurvivesBeingSaved(Route.LogbookEntry(CarId(car), EntryName("other"), untilSaved = EntryName(text)))
        }
    }

    @Test
    fun aPlaceThatAnOlderVersionSavedByAnIndexIsNotRestored() {
        assertEquals(null, Route.Saver.restore("logbook-entry:12:car:1"))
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
        assertEquals(Route.Car(CarId("a")), Route.HealthHistory(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.FreezeFrame(CarId("a"), DtcCode.parse("P0171")!!).back)
    }

    @Test
    fun backGoesFromAnEntryToTheLogbookToMaintenanceToTheCar() {
        val car = CarId("a")
        assertEquals(Route.Logbook(car), Route.LogbookEntry(car, belt).back)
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
        assertEquals(Route.Logbook(car, CameFrom.Home), Route.LogbookEntry(car, belt, CameFrom.Home).back)
        assertEquals(Route.Maintenance(car, CameFrom.Home), Route.ServiceIntervals(car, CameFrom.Home).back)
    }

    @Test
    fun shareScanGoesBackWhereItCameFrom() {
        val car = CarId("a")
        assertEquals(Route.Car(car), Route.ShareScan(Route.Car(car)).back)
        assertEquals(Route.Codes(car), Route.ShareScan(Route.Codes(car)).back)
        assertEquals(car, Route.ShareScan(Route.Codes(car)).car)
    }

    @Test
    fun shareLogbookGoesBackWhereItCameFrom() {
        val car = CarId("a")
        assertEquals(Route.Maintenance(car), Route.ShareHistory(Route.Maintenance(car)).back)
        assertEquals(Route.Logbook(car), Route.ShareHistory(Route.Logbook(car)).back)
        assertEquals(car, Route.ShareHistory(Route.Logbook(car)).car)
    }
}
