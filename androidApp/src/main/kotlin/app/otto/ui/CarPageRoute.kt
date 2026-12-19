package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import app.otto.garage.SavedCar
import app.otto.model.ServiceEntry
import app.otto.model.Units

class LogbookActions(val onLog: (ServiceEntry) -> Unit, val onEdit: (Int, ServiceEntry) -> Unit, val onDelete: (Int) -> Unit)

@Composable
fun CarPageRoute(page: Route.CarPage, car: SavedCar, units: Units, actions: LogbookActions, onGo: (Route) -> Unit, modifier: Modifier = Modifier) {
    val back = { onGo(page.back) }
    when (page) {
        is Route.Maintenance -> MaintenanceScreen(car, units, actions.onLog, onOpenLogbook = { onGo(Route.Logbook(car.id)) }, onBack = back, modifier)
        is Route.Logbook -> LogbookScreen(car, units, actions.onLog, onOpen = { onGo(Route.LogbookEntry(car.id, it)) }, onBack = back, modifier)
        is Route.LogbookEntry -> {
            val entry = car.maintenance.entries.getOrNull(page.at)
            if (entry == null) {
                LaunchedEffect(page) { back() }
            } else {
                LogbookEntryScreen(
                    car.name,
                    entry,
                    units,
                    onEdit = { actions.onEdit(page.at, it) },
                    onDelete = {
                        back()
                        actions.onDelete(page.at)
                    },
                    onBack = back,
                    modifier = modifier,
                )
            }
        }
    }
}
