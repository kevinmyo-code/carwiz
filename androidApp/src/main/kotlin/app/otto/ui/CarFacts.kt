package app.otto.ui

import androidx.compose.runtime.Immutable
import app.otto.garage.Health
import app.otto.garage.MonitorCount
import app.otto.garage.SavedCar
import app.otto.garage.criticalGaps
import app.otto.garage.health
import app.otto.model.CriticalGap
import app.otto.model.DistanceUnit
import app.otto.model.Units
import app.otto.obd.DtcCode
import kotlin.time.Instant

@Immutable
data class CarFacts(
    val health: Health,
    val stats: List<CarStat>,
    val topCode: DtcCode?,
    val gaps: List<CriticalGap>,
)

sealed interface CarStat {
    data class Codes(val count: Int) : CarStat

    data class Monitors(val ready: MonitorCount) : CarStat

    data class Odometer(val reading: Int, val unit: DistanceUnit) : CarStat
}

fun SavedCar.carFacts(units: Units, now: Instant): CarFacts {
    val reads = scans.lastOrNull()?.reads
    val stats = if (reads == null) {
        emptyList()
    } else {
        listOfNotNull(
            reads.codeCount()?.let(CarStat::Codes),
            reads.readyMonitors()?.let(CarStat::Monitors),
            odometers.current?.let { CarStat.Odometer(units.distance.fromMiles(it.miles), units.distance) },
        )
    }
    return CarFacts(health(), stats, reads?.topCode()?.code, criticalGaps(now))
}
