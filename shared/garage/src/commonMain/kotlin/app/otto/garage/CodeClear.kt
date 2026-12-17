package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.obd.DtcCode
import kotlin.time.Instant

sealed interface ClearEnd {
    data object Cleared : ClearEnd

    data class CameBack(val codes: List<DtcCode>) : ClearEnd

    data object Unconfirmed : ClearEnd
}

data class CodeClear(val at: Instant, val before: List<DtcCode>, val end: ClearEnd, val miles: Miles?)

val SavedCar.lastClear: CodeClear? get() = clears.maxByOrNull { it.at }

fun Garage.cleared(id: CarId, clear: CodeClear): Garage =
    copy(cars = cars.map { if (it.id == id) it.copy(clears = it.clears + clear) else it })
