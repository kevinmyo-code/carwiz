package app.otto.ios

import app.otto.garage.FixPick
import app.otto.garage.LogbookForm
import app.otto.garage.LogbookWork
import app.otto.model.RepairKind
import app.otto.model.ServiceItem
import app.otto.obd.DtcCode
import kotlinx.datetime.LocalDate

class LogbookFields(
    val year: Int,
    val month: Int,
    val day: Int,
    val work: LogbookWorkField,
    val mileage: String,
    val cost: String,
    val doneBy: String,
    val note: String,
    val fixCode: String?,
    val fixKind: String?,
) {
    internal fun form(): LogbookForm =
        LogbookForm(LocalDate(year, month, day), work.work(), mileage, cost, doneBy, note, fixCode?.let(DtcCode::parse)?.let { FixPick(it, fixKind?.let(RepairKind::ofWire)) })
}

sealed class LogbookWorkField {
    internal abstract fun work(): LogbookWork
}

class WrittenWorkField(val words: String) : LogbookWorkField() {
    override fun work(): LogbookWork = LogbookWork.Written(words)
}

class ListedWorkField(val item: String) : LogbookWorkField() {
    override fun work(): LogbookWork = LogbookWork.Listed(ServiceItem.valueOf(item))
}
