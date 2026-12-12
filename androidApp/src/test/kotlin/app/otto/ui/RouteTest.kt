package app.otto.ui

import androidx.compose.runtime.saveable.SaverScope
import app.otto.garage.CarId
import kotlin.test.Test
import kotlin.test.assertEquals

class RouteTest {
    private val scope = SaverScope { true }

    @Test
    fun everyRouteSurvivesBeingSaved() {
        listOf(Route.Home, Route.Garage, Route.AddCar, Route.Settings, Route.Car(CarId("car:1"))).forEach { route ->
            val saved = with(Route.Saver) { scope.save(route) }!!
            assertEquals(route, Route.Saver.restore(saved))
        }
    }

    @Test
    fun backLeadsHomeExceptFromAddCar() {
        assertEquals(null, Route.Home.back)
        assertEquals(Route.Home, Route.Car(CarId("a")).back)
        assertEquals(Route.Home, Route.Garage.back)
        assertEquals(Route.Home, Route.Settings.back)
        assertEquals(Route.Garage, Route.AddCar.back)
    }
}
