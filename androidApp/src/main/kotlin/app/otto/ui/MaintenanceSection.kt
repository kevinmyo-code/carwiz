package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.mostUrgentFirst
import app.otto.model.ServiceDue
import app.otto.model.Units

private const val MOST_DUE_ROWS = 3

@Composable
fun MaintenanceSection(car: SavedCar, due: List<ServiceDue>, units: Units, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val shown = due.mostUrgentFirst().take(MOST_DUE_ROWS)
    ListBlock(modifier, head = stringResource(R.string.maintenance)) {
        if (car.maintenance.entries.isEmpty()) BlockLine(stringResource(R.string.maintenance_empty))
        Ruled(shown) { ServiceDueRow(it, units) }
        if (shown.isNotEmpty()) Rule()
        OpenRow(stringResource(R.string.maintenance_and_logbook), odometerLine(car.odometers.current, units), onOpen)
    }
}
