package app.otto.ios

import app.otto.garage.LogbookForm
import kotlinx.datetime.LocalDate

class LogbookFields(
    val year: Int,
    val month: Int,
    val day: Int,
    val work: String,
    val mileage: String,
    val cost: String,
    val doneBy: String,
    val note: String,
) {
    internal fun form(): LogbookForm = LogbookForm(LocalDate(year, month, day), work, mileage, cost, doneBy, note)
}
