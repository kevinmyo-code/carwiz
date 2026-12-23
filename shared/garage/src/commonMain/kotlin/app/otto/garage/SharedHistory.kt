package app.otto.garage

import app.otto.model.EntryDetails
import app.otto.model.OdometerReading
import app.otto.model.Vin
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

data class HistoryShare(val vin: Boolean = true, val health: Boolean = true, val details: Boolean = false)

enum class LeftOut { Vin, Health, Details }

data class SharedVin(val vin: Vin, val readFromCar: Boolean)

data class SavedScans(val count: Int, val first: Instant)

data class SharedHistory(
    val vin: SharedVin?,
    val odometer: OdometerReading?,
    val scans: SavedScans?,
    val health: HealthTimeline?,
    val rows: List<LogbookRow>,
    val leftOut: Set<LeftOut>,
    val fromEarlierOwner: Instant? = null,
) {
    val entries: Int get() = rows.count { it is LogbookRow.Service }
    val isEmpty: Boolean get() = rows.isEmpty() && health == null
}

fun SavedCar.sharedHistory(share: HistoryShare, now: Instant, zone: TimeZone): SharedHistory = SharedHistory(
    vin = vin?.takeIf { share.vin }?.let { shown -> SharedVin(shown, readFromCar = vinSource == VinSource.Car) },
    odometer = odometers.lastRead,
    scans = scans.firstOrNull()?.let { SavedScans(scans.size, it.at) },
    health = if (share.health) healthTimeline(now, zone) else null,
    rows = logbook(zone).mapNotNull { it.sharedAs(share) },
    leftOut = leftOut(share),
    fromEarlierOwner = receivedAt,
)

private fun SavedCar.leftOut(share: HistoryShare): Set<LeftOut> = buildSet {
    if (!share.vin && vin != null) add(LeftOut.Vin)
    if (!share.health && (scans.isNotEmpty() || clears.isNotEmpty())) add(LeftOut.Health)
    if (!share.details && maintenance.entries.any { it.details != EntryDetails() }) add(LeftOut.Details)
}

private fun LogbookRow.sharedAs(share: HistoryShare): LogbookRow? = when (this) {
    is LogbookRow.Service -> if (share.details) this else LogbookRow.Service(entry.copy(details = EntryDetails()))
    is LogbookRow.CodesFound, is LogbookRow.Clear -> takeIf { share.health }
}
