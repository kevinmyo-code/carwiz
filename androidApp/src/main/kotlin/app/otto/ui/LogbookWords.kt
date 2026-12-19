package app.otto.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.ClearEnd
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Instant
import kotlinx.datetime.toJavaLocalDate

@Composable
internal fun doneText(done: DoneWhen): String = when (done) {
    is DoneWhen.On -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(done.day.toJavaLocalDate())
    is DoneWhen.About -> stringResource(R.string.maintenance_about, monthText(done.roughly))
}

private fun monthText(at: Instant): String {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMyyyy"), locale).format(phoneDate(at))
}

@Composable
internal fun workText(work: ServiceWork): String = when (work) {
    is ServiceWork.Listed -> stringResource(itemName(work.item))
    is ServiceWork.Described -> work.text
}

@StringRes
internal fun clearName(end: ClearEnd): Int = when (end) {
    ClearEnd.Cleared -> R.string.codes_cleared
    is ClearEnd.CameBack -> R.string.codes_came_back
    ClearEnd.Unconfirmed -> R.string.clear_unconfirmed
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
