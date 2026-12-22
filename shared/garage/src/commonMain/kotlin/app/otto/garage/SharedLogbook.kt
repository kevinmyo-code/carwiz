package app.otto.garage

import app.otto.model.EntryDetails
import app.otto.model.Miles
import app.otto.model.Vin

data class LogbookShare(val vin: Boolean = false, val details: Boolean = false, val codes: Boolean = false)

data class SharedLogbook(val vin: Vin?, val miles: Miles?, val rows: List<LogbookRow>) {
    val entries: Int get() = rows.count { it is LogbookRow.Service }
}

fun SavedCar.sharedLogbook(share: LogbookShare): SharedLogbook = SharedLogbook(
    vin = vin.takeIf { share.vin },
    miles = odometers.lastRead?.miles,
    rows = logbook().mapNotNull { it.sharedAs(share) },
)

private fun LogbookRow.sharedAs(share: LogbookShare): LogbookRow? = when (this) {
    is LogbookRow.Service -> if (share.details) this else LogbookRow.Service(entry.copy(details = EntryDetails()))
    is LogbookRow.CodesFound, is LogbookRow.Clear -> takeIf { share.codes }
}
