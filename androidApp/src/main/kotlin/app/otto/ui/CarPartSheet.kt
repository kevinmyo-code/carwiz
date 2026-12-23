package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.PartHistory
import app.otto.garage.model3d.CarSpot
import app.otto.model.Units

private const val NEWEST_ENTRIES = 2

@Composable
fun CarPartSheet(spot: CarSpot, history: PartHistory, units: Units, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(spot.label),
        onDismiss = onDismiss,
        buttons = { SecondButton(stringResource(R.string.close), onDismiss, Modifier.weight(1f)) },
    ) {
        val done = history.done.take(NEWEST_ENTRIES)
        Column {
            Ruled(history.due) { ServiceDueRow(it, units) }
            if (history.due.isNotEmpty() && done.isNotEmpty()) Rule()
            Ruled(done) { LogRow(doneText(it.done), workText(it.work), it.mileage, units) }
            if (history.due.isEmpty() && done.isEmpty()) Muted(stringResource(R.string.service_no_record))
        }
    }
}
