package app.otto.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.ClearEnd
import app.otto.garage.LogbookRow
import app.otto.model.DoneWhen
import app.otto.model.Miles
import app.otto.model.ServiceDue
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Instant
import kotlinx.datetime.toJavaLocalDate

@Composable
fun MaintenanceSection(rows: List<LogbookRow>, due: List<ServiceDue>, units: Units, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val logged = due.filterNot { it is ServiceDue.NoHistory }
    ListBlock(modifier, head = stringResource(R.string.maintenance)) {
        if (rows.isEmpty()) BlockLine(stringResource(R.string.maintenance_empty))
        Ruled(logged) { ServiceDueRow(it, units) }
        if (logged.isNotEmpty() && rows.isNotEmpty()) Rule()
        Ruled(rows) { row ->
            when (row) {
                is LogbookRow.Service -> LogRow(doneText(row.entry.done), workText(row.entry.work), row.entry.mileage, units)
                is LogbookRow.Clear -> LogRow(dayText(row.clear.at), stringResource(clearName(row.clear.end)), row.clear.miles, units)
            }
        }
        SecondButton(stringResource(R.string.logbook_add), onAdd, Modifier.fillMaxWidth().padding(top = OttoSpace.near, bottom = OttoSpace.row))
    }
}

@Composable
internal fun LogRow(day: String, name: String, mileage: Miles?, units: Units) {
    BlockRow(horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            Text(day, style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            Text(name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        }
        mileage?.let { miles ->
            Text(
                stringResource(R.string.odometer_reading, units.distance.fromMiles(miles), units.distance.symbol),
                style = OttoTheme.type.code,
                color = OttoTheme.colors.ink,
            )
        }
    }
}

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
private fun clearName(end: ClearEnd): Int = when (end) {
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
