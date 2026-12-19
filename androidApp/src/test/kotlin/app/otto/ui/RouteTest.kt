package app.otto.ui

import androidx.compose.runtime.saveable.SaverScope
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RouteTest {
    private val scope = SaverScope { true }

    @Test
    fun everyRouteSurvivesBeingSaved() {
        listOf(Route.Home, Route.Garage, Route.AddCar, Route.Adapter, Route.Settings, Route.Car(CarId("car:1")), Route.PastCalls, Route.Transcript(Instant.parse("2026-12-12T09:00:00.123Z")), Route.DriveHistory(CarId("drive-history:car"))).forEach { route ->
            val saved = with(Route.Saver) { scope.save(route) }!!
            assertEquals(route, Route.Saver.restore(saved))
        }
    }

    @Test
    fun backLeadsHomeExceptFromAddCarPastCallsATranscriptAndDriveHistory() {
        assertEquals(null, Route.Home.back)
        assertEquals(Route.Home, Route.Car(CarId("a")).back)
        assertEquals(Route.Home, Route.Garage.back)
        assertEquals(Route.Home, Route.Settings.back)
        assertEquals(Route.Home, Route.Adapter.back)
        assertEquals(Route.Garage, Route.AddCar.back)
        assertEquals(Route.Settings, Route.PastCalls.back)
        assertEquals(Route.PastCalls, Route.Transcript(Instant.parse("2026-12-12T09:00:00Z")).back)
        assertEquals(Route.Car(CarId("a")), Route.DriveHistory(CarId("a")).back)
    }
}
