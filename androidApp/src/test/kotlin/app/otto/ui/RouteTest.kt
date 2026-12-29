package app.otto.ui

import androidx.compose.runtime.saveable.SaverScope
import app.otto.garage.EntryName
import app.otto.garage.Garage
import app.otto.model.CarId
import app.otto.model.LeakingFluid
import app.otto.obd.DtcCode
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class RouteTest {
    private val scope = SaverScope { true }
    private val belt = EntryName("""{"description":"New belt","source":"App"}""")

    @Test
    fun everyRouteSurvivesBeingSaved() {
        listOf(
            Route.Home, Route.AddCar, Route.Adapter(), Route.Settings, Route.Notices, Route.Car(CarId("car:1")), Route.TroubleCode(CarId("car:1"), DtcCode.parse("P0171")!!), Route.TroubleCode(CarId("car:1"), DtcCode.parse("P0171")!!, Route.Codes(CarId("car:1"))), Route.Adapter(Route.TestResults(CarId("[a:1]"))), Route.Recalls(CarId("recalls:car")), Route.TestResults(CarId("test-results:car")),
            Route.LeakCheck(CarId("leak-check:car")), Route.LeakPlaces(CarId("leak:car:1"), LeakingFluid.Coolant), Route.EditDetails(CarId("car:1")), Route.EditDetails(CarId("[\"car\"]"), Route.Home), Route.EditDetails(CarId("car:1"), Route.Recalls(CarId("car:1"))),
            Route.RepairGuide(CarId("car:1"), "n52-coolant", Route.LeakPlaces(CarId("car:1"), LeakingFluid.Coolant)), Route.PastCalls, Route.Transcript(Instant.parse("2026-12-12T09:00:00.123Z")),
            Route.Maintenance(CarId("car:1")), Route.Logbook(CarId("car:1")), Route.LogbookEntry(CarId("car:1"), belt), Route.ServiceIntervals(CarId("car:1")), Route.DriveHistory(CarId("drive-history:car")), Route.Codes(CarId("codes:car")), Route.HealthHistory(CarId("health-history:car")),
            Route.RepairGuides(CarId("car:1")), Route.RepairGuide(CarId("car:1"), "n52-drive-belt"), Route.TakeCar(Route.Maintenance(CarId("take-car:1"))),
            Route.ShareHistory(Route.Maintenance(CarId("car:1"))), Route.ShareHistory(Route.Logbook(CarId("logbook:car"))), Route.ShareHistory(Route.HealthHistory(CarId("car:1"))),
            Route.ShareScan(Route.Car(CarId("codes:car"))), Route.ShareScan(Route.Codes(CarId("car:1"))),
            Route.LiveData(CarId("from-home:car")), Route.DriveHistory(CarId("car:1")), Route.Maintenance(CarId("car:1")),
            Route.Logbook(CarId("car:1")), Route.LogbookEntry(CarId("car:1"), belt), Route.ServiceIntervals(CarId("car:1")),
            Route.ShareHistory(Route.Logbook(CarId("car:1"))),
            Route.GiveCar(Route.ShareHistory(Route.HealthHistory(CarId("give-car:1")))),
        ).forEach(::assertSurvivesBeingSaved)
    }

    private fun assertSurvivesBeingSaved(route: Route) = assertEquals(route, Route.Saver.restore(with(Route.Saver) { scope.save(route) }!!))

    @Test
    fun anOpenEntrySurvivesBeingSavedWhateverItsCarAndWordsHold() {
        val odd = listOf("", ":", "from-home:entry:1", """a "quoted" \\ [x, y] {"z":1}""", "two\nlines\tand a tab", "Zoë 🚙 \u2028 \u0000", "null")
        for (car in odd) for (text in odd) {
            assertSurvivesBeingSaved(Route.LogbookEntry(CarId(car), EntryName(text)))
            assertSurvivesBeingSaved(Route.LogbookEntry(CarId(car), EntryName("other"), untilSaved = EntryName(text)))
        }
    }

    @Test
    fun aPlaceThatAnOlderVersionSavedByAnIndexOpensHome() {
        assertEquals(Route.Home, Route.Saver.restore("logbook-entry:12:car:1"))
    }

    @Test
    fun aPageThatAnOlderVersionSavedInAnotherShapeOpensHome() {
        val older = listOf("repair-guide:n52-drive-belt:car:1", "frame:P0171:car:1", "adapter", "trouble-code:P0420:car:1", "trouble-code:[\"car:1\"]", "transcript:today", "share-history:settings")
        older.forEach { assertEquals(Route.Home, Route.Saver.restore(it), it) }
    }

    @Test
    fun backLeadsHomeOrToTheCarOrToThePageThatOpenedIt() {
        assertEquals(null, Route.Home.back)
        assertEquals(Route.Home, Route.Car(CarId("a")).back)
        assertEquals(Route.Home, Route.Settings.back)
        assertEquals(Route.Home, Route.Adapter().back)
        assertEquals(Route.Home, Route.AddCar.back)
        assertEquals(Route.Settings, Route.PastCalls.back)
        assertEquals(Route.Settings, Route.Notices.back)
        assertEquals(Route.PastCalls, Route.Transcript(Instant.parse("2026-12-12T09:00:00Z")).back)
        assertEquals(Route.Car(CarId("a")), Route.DriveHistory(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.LiveData(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.Codes(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.HealthHistory(CarId("a")).back)
        assertEquals(Route.Car(CarId("a")), Route.TroubleCode(CarId("a"), DtcCode.parse("P0171")!!).back)
        assertEquals(Route.Codes(CarId("a")), Route.TroubleCode(CarId("a"), DtcCode.parse("P0171")!!, back = Route.Codes(CarId("a"))).back)
        assertEquals(Route.TestResults(CarId("a")), Route.Adapter(back = Route.TestResults(CarId("a"))).back)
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
    fun aCarSharesHomesPlaceSoEveryPageOfACarLeadsBackHome() {
        val car = Route.Car(CarId("a"))
        assertEquals(Route.Home.place, car.place)
        assertTrue(Route.Codes(car.id).leadsBackTo(Route.Home))
        assertTrue(Route.Logbook(car.id).leadsBackTo(car))
        assertFalse(Route.Home.leadsBackTo(car))
    }

    @Test
    fun aPageOfACarThatIsGoneShowsHome() {
        assertEquals(Route.Home, Route.Codes(CarId("a")).shownIn(Garage(), PastCalls.Kept(emptyList())))
    }

    @Test
    fun theCarChecksGoBackToTheCarAndTheLeakPlacesToThePicking() {
        val car = CarId("a")
        assertEquals(Route.Car(car), Route.Recalls(car).back)
        assertEquals(Route.Car(car), Route.TestResults(car).back)
        assertEquals(Route.Car(car), Route.LeakCheck(car).back)
        assertEquals(Route.LeakCheck(car), Route.LeakPlaces(car, LeakingFluid.Fuel).back)
    }

    @Test
    fun theDetailsFormAndARepairGuideGoBackWhereTheyCameFrom() {
        val car = CarId("a")
        val places = Route.LeakPlaces(car, LeakingFluid.EngineOil)
        assertEquals(Route.Car(car), Route.EditDetails(car).back)
        assertEquals(Route.Recalls(car), Route.EditDetails(car, Route.Recalls(car)).back)
        assertEquals(Route.RepairGuides(car), Route.RepairGuide(car, "n52-drive-belt").back)
        assertEquals(places, Route.RepairGuide(car, "n52-drive-belt", places).back)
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
