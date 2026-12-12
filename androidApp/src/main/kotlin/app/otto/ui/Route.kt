package app.otto.ui

import androidx.compose.runtime.saveable.Saver
import app.otto.garage.CarId

sealed interface Route {
    val back: Route?

    data object Home : Route {
        override val back: Route? = null
    }

    data object Garage : Route {
        override val back: Route = Home
    }

    data class Car(val id: CarId) : Route {
        override val back: Route = Home
    }

    data object AddCar : Route {
        override val back: Route = Garage
    }

    data object Settings : Route {
        override val back: Route = Home
    }

    data object PastCalls : Route {
        override val back: Route = Home
    }

    companion object {
        private const val CAR = "car:"
        private val savedNames: Map<String, Route> = mapOf("home" to Home, "garage" to Garage, "add-car" to AddCar, "settings" to Settings, "past-calls" to PastCalls)

        val Saver: Saver<Route, String> = Saver(
            save = { route -> if (route is Car) CAR + route.id.value else savedNames.entries.first { it.value == route }.key },
            restore = { saved -> if (saved.startsWith(CAR)) Car(CarId(saved.removePrefix(CAR))) else savedNames.getValue(saved) },
        )
    }
}
