package app.otto.garage

import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

sealed interface LogbookRow {
    val at: Instant

    data class Service(val entry: ServiceEntry) : LogbookRow {
        override val at: Instant get() = entry.done.roughly
    }

    data class CodesFound(override val at: Instant, val codes: List<DtcCode>, val miles: Miles?) : LogbookRow

    data class Clear(val clear: CodeClear) : LogbookRow {
        override val at: Instant get() = clear.at
    }
}

fun SavedCar.logbook(zone: TimeZone): List<LogbookRow> =
    (maintenance.entries.map(LogbookRow::Service) + codesFound() + clears.map(LogbookRow::Clear)).sortedByDescending { it.startsIn(zone) }

private fun LogbookRow.startsIn(zone: TimeZone): Instant = if (this is LogbookRow.Service) entry.done.span(zone).start else at

private fun SavedCar.codesFound(): List<LogbookRow.CodesFound> {
    var known = emptyMap<CodeKind, List<DtcCode>>()
    return scans.mapNotNull { scan ->
        val had = known.values.flatten().toSet()
        known = known + scan.reads.codeReads().mapNotNull { (kind, reading) -> (reading as? Reading.Read)?.let { kind to it.value } }
        val new = scan.reads.activeCodes().map { it.code }.filterNot { it in had }
        if (new.isEmpty()) null else LogbookRow.CodesFound(scan.at, new, odometerOf(scan)?.miles)
    }
}
