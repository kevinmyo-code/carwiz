package app.otto.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.ClearEnd
import app.otto.garage.LogbookRow
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.DtcCode
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate

@Composable
internal fun doneText(done: DoneWhen): String = when (done) {
    is DoneWhen.On -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(done.day.toJavaLocalDate())
    is DoneWhen.About -> stringResource(R.string.maintenance_about, monthText(done.roughly))
}

@Composable
internal fun rowDayText(row: LogbookRow): String =
    (row as? LogbookRow.Service)?.entry?.done?.let { shortDoneText(it) } ?: skeleton("MMMd").format(phoneDate(row.at))

@Composable
internal fun shortDoneText(done: DoneWhen): String = when (done) {
    is DoneWhen.On -> monthAndDay(done.day)
    is DoneWhen.About -> stringResource(R.string.maintenance_about, monthName(done.roughly))
}

internal fun monthName(at: Instant): String = skeleton("MMM").format(phoneDate(at))

internal fun monthName(day: LocalDate): String = skeleton("MMM").format(day.toJavaLocalDate())

internal fun rowMiles(row: LogbookRow): Miles? = when (row) {
    is LogbookRow.Service -> row.entry.mileage
    is LogbookRow.CodesFound -> row.miles
    is LogbookRow.Clear -> row.clear.miles
}

internal fun milesText(miles: Miles, units: Units): String = NumberFormat.getIntegerInstance().format(units.distance.fromMiles(miles))

internal fun codesText(codes: List<DtcCode>): String = codes.joinToString(", ") { it.value }

@StringRes
internal fun clearLine(end: ClearEnd): Int? = when (end) {
    ClearEnd.Cleared -> null
    is ClearEnd.CameBack -> R.string.logbook_clear_came_back
    ClearEnd.Unconfirmed -> R.string.logbook_clear_unconfirmed
}

internal fun costText(cost: Money): String {
    val format = NumberFormat.getCurrencyInstance()
    if (cost.cents % CENTS_IN_A_UNIT == 0L) format.maximumFractionDigits = 0
    return format.format(BigDecimal.valueOf(cost.cents, 2))
}

internal fun costFieldText(cost: Money): String {
    val format = NumberFormat.getNumberInstance()
    format.isGroupingUsed = false
    format.minimumFractionDigits = if (cost.cents % CENTS_IN_A_UNIT == 0L) 0 else 2
    return format.format(BigDecimal.valueOf(cost.cents, 2))
}

private const val CENTS_IN_A_UNIT = 100L

private fun monthText(at: Instant): String = skeleton("MMMyyyy").format(phoneDate(at))

private fun skeleton(fields: String): DateTimeFormatter {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, fields), locale)
}

@Composable
internal fun workText(work: ServiceWork): String = when (work) {
    is ServiceWork.Listed -> stringResource(itemName(work.item))
    is ServiceWork.Described -> work.text
}

@StringRes
internal fun itemName(item: ServiceItem): Int = when (item) {
    ServiceItem.OilChange -> R.string.service_oil_change
    ServiceItem.TireRotation -> R.string.service_tire_rotation
    ServiceItem.BrakePads -> R.string.service_brake_pads
}

@StringRes
internal fun addedBy(source: EntrySource): Int = when (source) {
    EntrySource.Call -> R.string.entry_added_on_call
    EntrySource.App -> R.string.entry_added_by_you
}
