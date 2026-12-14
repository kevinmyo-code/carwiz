package app.otto.ui

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.MaintenanceLog
import app.otto.model.DoneWhen
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Instant
import kotlin.time.toJavaInstant

@Composable
fun MaintenanceSection(log: MaintenanceLog, units: Units, modifier: Modifier = Modifier) {
    Section(modifier) {
        SectionTitle(stringResource(R.string.maintenance))
        val entries = log.newestFirst()
        if (entries.isEmpty()) Muted(stringResource(R.string.maintenance_empty))
        entries.forEach { EntryRow(it, units) }
    }
}

@Composable
private fun EntryRow(entry: ServiceEntry, units: Units) {
    RuledRow(horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            Text(doneText(entry.done).uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            Text(stringResource(itemName(entry.item)), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        }
        entry.mileage?.let { miles ->
            Text(
                stringResource(R.string.odometer_reading, units.distance.fromMiles(miles), units.distance.symbol),
                style = OttoTheme.type.code,
                color = OttoTheme.colors.ink,
            )
        }
    }
}

@Composable
private fun doneText(done: DoneWhen): String = when (done) {
    is DoneWhen.On -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(givenDate(done.day))
    is DoneWhen.About -> stringResource(R.string.maintenance_about, monthText(done.roughly))
}

private fun monthText(at: Instant): String {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMyyyy"), locale).format(phoneDate(at))
}

private fun givenDate(midnightUtc: Instant) = midnightUtc.toJavaInstant().atZone(ZoneOffset.UTC).toLocalDate()

private fun phoneDate(at: Instant) = at.toJavaInstant().atZone(ZoneId.systemDefault()).toLocalDate()

@StringRes
private fun itemName(item: ServiceItem): Int = when (item) {
    ServiceItem.OilChange -> R.string.service_oil_change
    ServiceItem.TireRotation -> R.string.service_tire_rotation
    ServiceItem.BrakePads -> R.string.service_brake_pads
}
