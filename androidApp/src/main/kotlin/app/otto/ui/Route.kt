package app.otto.ui

import androidx.compose.runtime.saveable.Saver
import app.otto.model.CarId
import app.otto.obd.DtcCode
import kotlin.time.Instant

enum class CameFrom {
    Home,
    Car,
    ;

    fun backTo(car: CarId): Route = when (this) {
        Home -> Route.Home
        Car -> Route.Car(car)
    }
}

sealed interface Route {
    val back: Route?

    sealed interface Opened : Route {
        val from: CameFrom
    }

    data object Home : Route {
        override val back: Route? = null
    }

    data object Garage : Route {
        override val back: Route = Home
    }

    data class Car(val id: CarId) : Route {
        override val back: Route = Home
    }

    data class LiveData(val car: CarId, override val from: CameFrom = CameFrom.Car) : Opened {
        override val back: Route = from.backTo(car)
    }

    data class Codes(val car: CarId) : Route {
        override val back: Route = Car(car)
    }

    data class DriveHistory(val car: CarId, override val from: CameFrom = CameFrom.Car) : Opened {
        override val back: Route = from.backTo(car)
    }

    data class FreezeFrame(val car: CarId, val code: DtcCode) : Route {
        override val back: Route = Car(car)
    }

    data class AddCar(override val back: Route = Garage) : Route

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

    data object Notices : Route {
        override val back: Route = Settings
    }

    data class Transcript(val started: Instant) : Route {
        override val back: Route = PastCalls
    }

    sealed interface CarPage : Route {
        val car: CarId
        override val back: Route
    }

    sealed interface SharesLogbook : CarPage

    data class Maintenance(override val car: CarId, override val from: CameFrom = CameFrom.Car) : SharesLogbook, Opened {
        override val back: Route = from.backTo(car)
    }

    data class Logbook(override val car: CarId, override val from: CameFrom = CameFrom.Car) : SharesLogbook, Opened {
        override val back: Route = Maintenance(car, from)
    }

    data class ShareLogbook(override val back: SharesLogbook) : CarPage {
        override val car: CarId = back.car
    }

    data class LogbookEntry(override val car: CarId, val at: Int, override val from: CameFrom = CameFrom.Car) : CarPage, Opened {
        override val back: Route = Logbook(car, from)
    }

    data class ServiceIntervals(override val car: CarId, override val from: CameFrom = CameFrom.Car) : CarPage, Opened {
        override val back: Route = Maintenance(car, from)
    }

    data class RepairGuides(override val car: CarId) : CarPage {
        override val back: Route = Car(car)
    }

    data class RepairGuide(override val car: CarId, val guide: String) : CarPage {
        override val back: Route = RepairGuides(car)
    }

    companion object {
        private const val FROM_HOME = "from-home:"
        private const val CAR = "car:"
        private const val TRANSCRIPT = "transcript:"
        private const val MAINTENANCE = "maintenance:"
        private const val LOGBOOK = "logbook:"
        private const val LOGBOOK_ENTRY = "logbook-entry:"
        private const val SERVICE_INTERVALS = "service-intervals:"
        private const val SHARE_LOGBOOK = "share-logbook:"
        private const val LIVE_DATA = "live-data:"
        private const val DRIVE_HISTORY = "drive-history:"
        private const val CODES = "codes:"
        private const val FRAME = "frame:"
        private const val REPAIR_GUIDES = "repair-guides:"
        private const val REPAIR_GUIDE = "repair-guide:"
        private val savedNames: Map<String, Route> = mapOf("home" to Home, "garage" to Garage, "add-car" to AddCar(), "add-car-from-home" to AddCar(Home), "adapter" to Adapter, "settings" to Settings, "memory" to Memory, "past-calls" to PastCalls, "notices" to Notices)

        val Saver: Saver<Route, String> = Saver(save = { saved(it) }, restore = { restored(it) })

        private fun saved(route: Route): String = (if ((route as? Opened)?.from == CameFrom.Home) FROM_HOME else "") + savedPlace(route)

        private fun savedPlace(route: Route): String = when (route) {
            is Car -> CAR + route.id.value
            is LiveData -> LIVE_DATA + route.car.value
            is Transcript -> TRANSCRIPT + route.started.toEpochMilliseconds()
            is Maintenance -> MAINTENANCE + route.car.value
            is Logbook -> LOGBOOK + route.car.value
            is LogbookEntry -> LOGBOOK_ENTRY + route.at + ":" + route.car.value
            is ServiceIntervals -> SERVICE_INTERVALS + route.car.value
            is ShareLogbook -> SHARE_LOGBOOK + saved(route.back)
            is DriveHistory -> DRIVE_HISTORY + route.car.value
            is Codes -> CODES + route.car.value
            is FreezeFrame -> FRAME + route.code.value + ":" + route.car.value
            is RepairGuides -> REPAIR_GUIDES + route.car.value
            is RepairGuide -> REPAIR_GUIDE + route.guide + ":" + route.car.value
            else -> savedNames.entries.first { it.value == route }.key
        }

        private fun restored(saved: String): Route =
            if (saved.startsWith(FROM_HOME)) restoredPlace(saved.removePrefix(FROM_HOME), CameFrom.Home) else restoredPlace(saved, CameFrom.Car)

        private fun restoredPlace(saved: String, from: CameFrom): Route = when {
            saved.startsWith(CAR) -> Car(CarId(saved.removePrefix(CAR)))
            saved.startsWith(LIVE_DATA) -> LiveData(CarId(saved.removePrefix(LIVE_DATA)), from)
            saved.startsWith(DRIVE_HISTORY) -> DriveHistory(CarId(saved.removePrefix(DRIVE_HISTORY)), from)
            saved.startsWith(CODES) -> Codes(CarId(saved.removePrefix(CODES)))
            saved.startsWith(TRANSCRIPT) -> Transcript(Instant.fromEpochMilliseconds(saved.removePrefix(TRANSCRIPT).toLong()))
            saved.startsWith(MAINTENANCE) -> Maintenance(CarId(saved.removePrefix(MAINTENANCE)), from)
            saved.startsWith(LOGBOOK_ENTRY) -> saved.removePrefix(LOGBOOK_ENTRY).split(":", limit = 2).let { (at, car) -> LogbookEntry(CarId(car), at.toInt(), from) }
            saved.startsWith(LOGBOOK) -> Logbook(CarId(saved.removePrefix(LOGBOOK)), from)
            saved.startsWith(SERVICE_INTERVALS) -> ServiceIntervals(CarId(saved.removePrefix(SERVICE_INTERVALS)), from)
            saved.startsWith(SHARE_LOGBOOK) -> ShareLogbook(restored(saved.removePrefix(SHARE_LOGBOOK)) as SharesLogbook)
            saved.startsWith(FRAME) -> frameRoute(saved.removePrefix(FRAME))
            saved.startsWith(REPAIR_GUIDES) -> RepairGuides(CarId(saved.removePrefix(REPAIR_GUIDES)))
            saved.startsWith(REPAIR_GUIDE) -> saved.removePrefix(REPAIR_GUIDE).split(":", limit = 2).let { (guide, car) -> RepairGuide(CarId(car), guide) }
            else -> savedNames.getValue(saved)
        }

        private fun frameRoute(saved: String): FreezeFrame {
            val (code, car) = saved.split(":", limit = 2)
            return FreezeFrame(CarId(car), checkNotNull(DtcCode.parse(code)) { "no trouble code in $saved" })
        }
    }
}
