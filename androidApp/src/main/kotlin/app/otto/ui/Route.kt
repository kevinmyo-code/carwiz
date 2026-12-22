package app.otto.ui

import androidx.compose.runtime.saveable.Saver
import app.otto.garage.EntryName
import app.otto.garage.MaintenanceLog
import app.otto.garage.entryName
import app.otto.model.CarId
import app.otto.model.LeakingFluid
import app.otto.model.ServiceEntry
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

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

    sealed interface SharesScan : Route

    data class Car(val id: CarId) : SharesScan {
        override val back: Route = Home
    }

    data class LiveData(val car: CarId, override val from: CameFrom = CameFrom.Car) : Opened {
        override val back: Route = from.backTo(car)
    }

    data class Codes(val car: CarId) : SharesScan {
        override val back: Route = Car(car)
    }

    data class DriveHistory(val car: CarId, override val from: CameFrom = CameFrom.Car) : Opened {
        override val back: Route = from.backTo(car)
    }

    data class HealthHistory(override val car: CarId) : SharesHistory {
        override val back: Route = Car(car)
    }

    sealed interface CheckPage : Route {
        val car: CarId
        override val back: Route
    }

    data class TroubleCode(override val car: CarId, val code: DtcCode) : CheckPage {
        override val back: Route = Car(car)
    }

    data class Recalls(override val car: CarId) : CheckPage {
        override val back: Route = Car(car)
    }

    data class TestResults(override val car: CarId) : CheckPage {
        override val back: Route = Car(car)
    }

    data class LeakCheck(override val car: CarId) : CheckPage {
        override val back: Route = Car(car)
    }

    data class LeakPlaces(override val car: CarId, val fluid: LeakingFluid) : CheckPage {
        override val back: Route = LeakCheck(car)
    }

    data class EditDetails(override val car: CarId, override val back: Route = Car(car)) : CheckPage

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

    sealed interface SharesHistory : Route {
        val car: CarId
    }

    data class Maintenance(override val car: CarId, override val from: CameFrom = CameFrom.Car) : CarPage, SharesHistory, Opened {
        override val back: Route = from.backTo(car)
    }

    data class Logbook(override val car: CarId, override val from: CameFrom = CameFrom.Car) : CarPage, SharesHistory, Opened {
        override val back: Route = Maintenance(car, from)
    }

    data class ShareHistory(override val back: SharesHistory) : CarPage {
        override val car: CarId = back.car
    }

    data class GiveCar(override val back: ShareHistory) : CarPage {
        override val car: CarId = back.car
    }

    data class ShareScan(override val back: SharesScan) : CarPage {
        override val car: CarId = when (back) {
            is Car -> back.id
            is Codes -> back.car
        }
    }

    data class LogbookEntry(override val car: CarId, val entry: EntryName, override val from: CameFrom = CameFrom.Car, val untilSaved: EntryName? = null) : CarPage, Opened {
        override val back: Route = Logbook(car, from)

        fun shownIn(log: MaintenanceLog): ServiceEntry? = log.entryNamed(entry) ?: untilSaved?.let(log::entryNamed)

        fun edited(was: ServiceEntry, now: ServiceEntry): LogbookEntry = copy(entry = now.entryName, untilSaved = was.entryName)
    }

    data class ServiceIntervals(override val car: CarId, override val from: CameFrom = CameFrom.Car) : CarPage, Opened {
        override val back: Route = Maintenance(car, from)
    }

    data class RepairGuides(override val car: CarId) : CarPage {
        override val back: Route = Car(car)
    }

    data class RepairGuide(override val car: CarId, val guide: String, override val back: Route = RepairGuides(car)) : CarPage

    data class Car3d(override val car: CarId) : CarPage {
        override val back: Route = Car(car)
    }

    data class CarWalk(override val car: CarId) : CarPage {
        override val back: Route = Car3d(car)
    }

    data class TakeCar(override val back: Route) : Route

    companion object {
        private const val FROM_HOME = "from-home:"
        private const val CAR = "car:"
        private const val TRANSCRIPT = "transcript:"
        private const val MAINTENANCE = "maintenance:"
        private const val LOGBOOK = "logbook:"
        private const val LOGBOOK_ENTRY = "entry:"
        private const val SERVICE_INTERVALS = "service-intervals:"
        private const val SHARE_HISTORY = "share-history:"
        private const val GIVE_CAR = "give-car:"
        private const val SHARE_SCAN = "share-scan:"
        private const val LIVE_DATA = "live-data:"
        private const val DRIVE_HISTORY = "drive-history:"
        private const val HEALTH_HISTORY = "health-history:"
        private const val CODES = "codes:"
        private const val TROUBLE_CODE = "trouble-code:"
        private const val RECALLS = "recalls:"
        private const val TEST_RESULTS = "test-results:"
        private const val LEAK_CHECK = "leak-check:"
        private const val LEAK_PLACES = "leak-places:"
        private const val EDIT_DETAILS = "edit-details:"
        private const val REPAIR_GUIDES = "repair-guides:"
        private const val REPAIR_GUIDE = "open-repair-guide:"
        private const val CAR_3D = "car-3d:"
        private const val CAR_WALK = "car-walk:"
        private const val TAKE_CAR = "take-car:"
        private val savedNames: Map<String, Route> = mapOf("home" to Home, "garage" to Garage, "add-car" to AddCar(), "add-car-from-home" to AddCar(Home), "adapter" to Adapter, "settings" to Settings, "memory" to Memory, "past-calls" to PastCalls, "notices" to Notices)

        val Saver: Saver<Route, String> = Saver(save = { saved(it) }, restore = { restored(it) })

        fun saved(route: Route): String = (if ((route as? Opened)?.from == CameFrom.Home) FROM_HOME else "") + savedPlace(route)

        private fun savedPlace(route: Route): String = when (route) {
            is Car -> CAR + route.id.value
            is LiveData -> LIVE_DATA + route.car.value
            is Transcript -> TRANSCRIPT + route.started.toEpochMilliseconds()
            is Maintenance -> MAINTENANCE + route.car.value
            is Logbook -> LOGBOOK + route.car.value
            is LogbookEntry -> LOGBOOK_ENTRY + listOfNotNull(route.car.value, route.entry.value, route.untilSaved?.value).joined()
            is ServiceIntervals -> SERVICE_INTERVALS + route.car.value
            is ShareHistory -> SHARE_HISTORY + saved(route.back)
            is GiveCar -> GIVE_CAR + saved(route.back)
            is ShareScan -> SHARE_SCAN + saved(route.back)
            is DriveHistory -> DRIVE_HISTORY + route.car.value
            is HealthHistory -> HEALTH_HISTORY + route.car.value
            is Codes -> CODES + route.car.value
            is TroubleCode -> TROUBLE_CODE + route.code.value + ":" + route.car.value
            is Recalls -> RECALLS + route.car.value
            is TestResults -> TEST_RESULTS + route.car.value
            is LeakCheck -> LEAK_CHECK + route.car.value
            is LeakPlaces -> LEAK_PLACES + route.fluid.name + ":" + route.car.value
            is EditDetails -> EDIT_DETAILS + listOf(route.car.value, saved(route.back)).joined()
            is RepairGuides -> REPAIR_GUIDES + route.car.value
            is RepairGuide -> REPAIR_GUIDE + listOf(route.car.value, route.guide, saved(route.back)).joined()
            is Car3d -> CAR_3D + route.car.value
            is CarWalk -> CAR_WALK + route.car.value
            is TakeCar -> TAKE_CAR + saved(route.back)
            else -> savedNames.entries.first { it.value == route }.key
        }

        private fun restored(saved: String): Route? =
            if (saved.startsWith(FROM_HOME)) restoredPlace(saved.removePrefix(FROM_HOME), CameFrom.Home) else restoredPlace(saved, CameFrom.Car)

        private fun restoredPlace(saved: String, from: CameFrom): Route? = when {
            saved.startsWith(CAR) -> Car(CarId(saved.removePrefix(CAR)))
            saved.startsWith(LIVE_DATA) -> LiveData(CarId(saved.removePrefix(LIVE_DATA)), from)
            saved.startsWith(DRIVE_HISTORY) -> DriveHistory(CarId(saved.removePrefix(DRIVE_HISTORY)), from)
            saved.startsWith(HEALTH_HISTORY) -> HealthHistory(CarId(saved.removePrefix(HEALTH_HISTORY)))
            saved.startsWith(CODES) -> Codes(CarId(saved.removePrefix(CODES)))
            saved.startsWith(TRANSCRIPT) -> Transcript(Instant.fromEpochMilliseconds(saved.removePrefix(TRANSCRIPT).toLong()))
            saved.startsWith(MAINTENANCE) -> Maintenance(CarId(saved.removePrefix(MAINTENANCE)), from)
            saved.startsWith(LOGBOOK_ENTRY) -> entryRoute(saved.removePrefix(LOGBOOK_ENTRY), from)
            saved.startsWith(LOGBOOK) -> Logbook(CarId(saved.removePrefix(LOGBOOK)), from)
            saved.startsWith(SERVICE_INTERVALS) -> ServiceIntervals(CarId(saved.removePrefix(SERVICE_INTERVALS)), from)
            saved.startsWith(SHARE_HISTORY) -> ShareHistory(restored(saved.removePrefix(SHARE_HISTORY)) as SharesHistory)
            saved.startsWith(GIVE_CAR) -> GiveCar(restored(saved.removePrefix(GIVE_CAR)) as ShareHistory)
            saved.startsWith(SHARE_SCAN) -> ShareScan(restored(saved.removePrefix(SHARE_SCAN)) as SharesScan)
            saved.startsWith(TROUBLE_CODE) -> troubleCodeRoute(saved.removePrefix(TROUBLE_CODE))
            saved.startsWith(RECALLS) -> Recalls(CarId(saved.removePrefix(RECALLS)))
            saved.startsWith(TEST_RESULTS) -> TestResults(CarId(saved.removePrefix(TEST_RESULTS)))
            saved.startsWith(LEAK_CHECK) -> LeakCheck(CarId(saved.removePrefix(LEAK_CHECK)))
            saved.startsWith(LEAK_PLACES) -> saved.removePrefix(LEAK_PLACES).split(":", limit = 2).let { (fluid, car) -> LeakPlaces(CarId(car), LeakingFluid.valueOf(fluid)) }
            saved.startsWith(EDIT_DETAILS) -> saved.removePrefix(EDIT_DETAILS).parts().let { (car, back) -> restored(back)?.let { EditDetails(CarId(car), it) } }
            saved.startsWith(REPAIR_GUIDES) -> RepairGuides(CarId(saved.removePrefix(REPAIR_GUIDES)))
            saved.startsWith(REPAIR_GUIDE) -> saved.removePrefix(REPAIR_GUIDE).parts().let { (car, guide, back) -> restored(back)?.let { RepairGuide(CarId(car), guide, it) } }
            saved.startsWith(CAR_3D) -> Car3d(CarId(saved.removePrefix(CAR_3D)))
            saved.startsWith(CAR_WALK) -> CarWalk(CarId(saved.removePrefix(CAR_WALK)))
            saved.startsWith(TAKE_CAR) -> restored(saved.removePrefix(TAKE_CAR))?.let(::TakeCar)
            else -> savedNames[saved]
        }

        private fun List<String>.joined(): String = JsonArray(map(::JsonPrimitive)).toString()

        private fun String.parts(): List<String> = Json.parseToJsonElement(this).jsonArray.map { it.jsonPrimitive.content }

        private fun entryRoute(saved: String, from: CameFrom): LogbookEntry {
            val names = saved.parts()
            return LogbookEntry(CarId(names[0]), EntryName(names[1]), from, names.getOrNull(2)?.let(::EntryName))
        }

        private fun troubleCodeRoute(saved: String): TroubleCode {
            val (code, car) = saved.split(":", limit = 2)
            return TroubleCode(CarId(car), checkNotNull(DtcCode.parse(code)) { "no trouble code in $saved" })
        }
    }
}
