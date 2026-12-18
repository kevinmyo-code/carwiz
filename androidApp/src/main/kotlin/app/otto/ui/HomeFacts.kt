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
data class HomeFacts(
    val health: Health,
    val stats: List<HomeStat>,
    val topCode: DtcCode?,
    val gaps: List<CriticalGap>,
)

sealed interface HomeStat {
    data class Codes(val count: Int) : HomeStat

    data class Monitors(val ready: MonitorCount) : HomeStat

    data class Odometer(val reading: Int, val unit: DistanceUnit) : HomeStat
}

fun SavedCar.homeFacts(units: Units, now: Instant): HomeFacts {
    val reads = scans.lastOrNull()?.reads
    val stats = if (reads == null) {
        emptyList()
    } else {
        listOfNotNull(
            reads.codeCount()?.let(HomeStat::Codes),
            reads.readyMonitors()?.let(HomeStat::Monitors),
            odometers.current?.let { HomeStat.Odometer(units.distance.fromMiles(it.miles), units.distance) },
        )
    }
    return HomeFacts(health(), stats, reads?.topCode()?.code, criticalGaps(now))
}
