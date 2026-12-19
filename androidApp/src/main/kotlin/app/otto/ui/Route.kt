package app.otto.ui

import androidx.compose.runtime.saveable.Saver
import app.otto.model.CarId
import kotlin.time.Instant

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

    data class DriveHistory(val car: CarId) : Route {
        override val back: Route = Car(car)
    }

    data object AddCar : Route {
        override val back: Route = Garage
    }

    data object Adapter : Route {
        override val back: Route = Home
    }

    data object Settings : Route {
        override val back: Route = Home
    }

    data object Memory : Route {
        override val back: Route = Settings
    }

    data object PastCalls : Route {
        override val back: Route = Settings
    }

    data class Transcript(val started: Instant) : Route {
        override val back: Route = PastCalls
    }

    companion object {
        private const val CAR = "car:"
        private const val TRANSCRIPT = "transcript:"
        private const val DRIVE_HISTORY = "drive-history:"
        private val savedNames: Map<String, Route> = mapOf("home" to Home, "garage" to Garage, "add-car" to AddCar, "adapter" to Adapter, "settings" to Settings, "memory" to Memory, "past-calls" to PastCalls)

        val Saver: Saver<Route, String> = Saver(
            save = { route ->
                when (route) {
                    is Car -> CAR + route.id.value
                    is Transcript -> TRANSCRIPT + route.started.toEpochMilliseconds()
                    is DriveHistory -> DRIVE_HISTORY + route.car.value
                    else -> savedNames.entries.first { it.value == route }.key
                }
            },
            restore = { saved ->
                when {
                    saved.startsWith(CAR) -> Car(CarId(saved.removePrefix(CAR)))
                    saved.startsWith(DRIVE_HISTORY) -> DriveHistory(CarId(saved.removePrefix(DRIVE_HISTORY)))
                    saved.startsWith(TRANSCRIPT) -> Transcript(Instant.fromEpochMilliseconds(saved.removePrefix(TRANSCRIPT).toLong()))
                    else -> savedNames.getValue(saved)
                }
            },
        )
    }
}
