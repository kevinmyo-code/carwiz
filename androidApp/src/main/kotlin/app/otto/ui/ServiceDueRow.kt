package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.model.Miles
import app.otto.model.RoughSpan
import app.otto.model.ServiceDue
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun ServiceDueRow(due: ServiceDue, units: Units) {
    BlockRow(horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
            Text(stringResource(dueName(due.item)), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Text(dueLine(due, units), style = OttoTheme.type.small, color = if (due is ServiceDue.NotDue) OttoTheme.colors.muted else OttoTheme.colors.fault)
        }
        when (due) {
            is ServiceDue.Overdue -> Chip(stringResource(R.string.service_chip_overdue), ChipTone.Overdue)
            is ServiceDue.DueSoon -> Chip(stringResource(R.string.service_chip_due), ChipTone.Alert)
            is ServiceDue.NotDue, is ServiceDue.NoHistory -> Unit
        }
    }
}

@Composable
private fun dueLine(due: ServiceDue, units: Units): String = when (due) {
    is ServiceDue.Overdue -> stringResource(
        R.string.service_overdue_by,
        joined(R.string.service_due_and, listOfNotNull(due.milesOver?.let { distance(it, units) }, due.daysOver?.let { span(it) })),
    )
    is ServiceDue.DueSoon -> dueIn(due.milesLeft, due.daysLeft, units)
    is ServiceDue.NotDue -> dueIn(due.milesLeft, due.daysLeft, units)
    is ServiceDue.NoHistory -> error("a service with no history has no due line")
}

@Composable
private fun dueIn(milesLeft: Miles?, daysLeft: Int, units: Units): String =
    stringResource(R.string.service_due_in, joined(R.string.service_due_or, listOfNotNull(milesLeft?.let { distance(it, units) }, span(daysLeft))))

@Composable
private fun joined(@StringRes pair: Int, parts: List<String>): String = parts.reduce { first, second -> stringResource(pair, first, second) }

@Composable
private fun distance(miles: Miles, units: Units): String = stringResource(R.string.odometer_reading, units.distance.fromMiles(miles), units.distance.symbol)

@Composable
private fun span(days: Int): String = when (val span = RoughSpan.of(days)) {
    is RoughSpan.Days -> pluralStringResource(R.plurals.service_days, span.count, span.count)
    is RoughSpan.Months -> pluralStringResource(R.plurals.service_months, span.count, span.count)
}

@StringRes
private fun dueName(item: ServiceItem): Int = when (item) {
    ServiceItem.OilChange -> R.string.service_oil_change
    ServiceItem.TireRotation -> R.string.service_tire_rotation
    ServiceItem.BrakePads -> R.string.service_brake_check
}
