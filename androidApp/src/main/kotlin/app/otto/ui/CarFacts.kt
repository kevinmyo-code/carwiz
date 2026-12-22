package app.otto.ui

import androidx.compose.runtime.Immutable
import app.otto.garage.Health
import app.otto.garage.MonitorCount
import app.otto.garage.SavedCar
import app.otto.garage.criticalGaps
import app.otto.garage.health
import app.otto.model.CriticalGap
import app.otto.model.DistanceUnit
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.time.Instant

@Immutable
data class CarFacts(
    val health: Health,
    val stats: List<CarStat>,
    val gaps: List<CriticalGap>,
)

sealed interface CarStat {
    data class Codes(val count: Int) : CarStat

    data class Monitors(val ready: MonitorCount) : CarStat

    data class Odometer(val reading: Int, val unit: DistanceUnit, val estimated: Boolean) : CarStat
}

fun SavedCar.carFacts(units: Units, now: Instant): CarFacts {
    val reads = scans.lastOrNull()?.reads
    val stats = if (reads == null) {
        emptyList()
    } else {
        listOfNotNull(
            reads.codeCount()?.let(CarStat::Codes),
            reads.readyMonitors()?.let(CarStat::Monitors),
            odometers.current?.let { CarStat.Odometer(units.distance.fromMiles(it.miles), units.distance, it.source == OdometerSource.Estimated) },
        )
    }
    return CarFacts(health(), stats, criticalGaps(now))
}
