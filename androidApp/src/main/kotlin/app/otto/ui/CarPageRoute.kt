package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.otto.garage.EntryName
import app.otto.garage.LogbookFormRead
import app.otto.garage.SavedCar
import app.otto.garage.entry
import app.otto.garage.entryName
import app.otto.garage.fixProblems
import app.otto.garage.guide.checkedRepairGuides
import app.otto.model.ServiceInterval
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units

class LogbookActions(
    val onLog: (LogbookFormRead.Ready) -> Unit,
    val onEdit: (was: ServiceEntry, now: LogbookFormRead.Ready) -> Unit,
    val onDelete: (ServiceEntry) -> Unit,
    val onIntervals: (Map<ServiceItem, ServiceInterval>) -> Unit,
    val onOdometer: (Miles) -> Unit,
)

@Composable
fun CarPageRoute(page: Route.CarPage, car: SavedCar, units: Units, synced: Boolean, actions: LogbookActions, giving: GiveActions, onGo: (Route) -> Unit, modifier: Modifier = Modifier, car3d: Car3dTrial? = null) {
    val back = { onGo(page.back) }
    when (page) {
        is Route.Maintenance -> MaintenanceScreen(
            car,
            units,
            actions.onLog,
            actions.onOdometer,
            onOpenLogbook = { onGo(Route.Logbook(car.id)) },
            onOpenIntervals = { onGo(Route.ServiceIntervals(car.id)) },
            onOpenShare = { onGo(Route.ShareHistory(page)) },
            onBack = back,
            modifier = modifier,
        )
        is Route.ServiceIntervals -> ServiceIntervalsScreen(
            car,
            units,
            onSave = {
                back()
                actions.onIntervals(it)
            },
            onBack = back,
            modifier = modifier,
        )
        is Route.Logbook -> LogbookScreen(
            car,
            units,
            actions.onLog,
            onOpen = { onGo(Route.LogbookEntry(car.id, it)) },
            onShare = { onGo(Route.ShareHistory(page)) },
            onBack = back,
            modifier = modifier,
        )
        is Route.RepairGuides -> RepairGuidesScreen(
            car.name,
            checkedRepairGuides.forCar(car.details),
            onOpen = { onGo(Route.RepairGuide(car.id, it.id)) },
            onBack = back,
            modifier = modifier,
        )
        is Route.RepairGuide -> {
            val guide = checkedRepairGuides.forCar(car.details).firstOrNull { it.id == page.guide }
            if (guide == null) {
                LaunchedEffect(page) { back() }
            } else {
                RepairGuideScreen(car.name, guide, onBack = back, modifier = modifier)
            }
        }
        is Route.ShareHistory -> ShareHistoryScreen(car, units, rememberHistorySharing(car.name), onGive = { onGo(Route.GiveCar(page)) }, onBack = back, modifier = modifier)
        is Route.GiveCar -> GiveCarRoute(car, synced, giving, onBack = back, modifier = modifier)
        is Route.Car3d -> if (car3d == null) {
            LaunchedEffect(page) { back() }
        } else {
            Car3dRoute(car, car3d.models, units, onPhotograph = { onGo(Route.CarWalk(car.id)) }, onBack = back, modifier = modifier)
        }
        is Route.CarWalk -> if (car3d == null) {
            LaunchedEffect(page) { back() }
        } else {
            CarWalkRoute(
                car,
                car3d.walk,
                car3d.gear,
                onBuild = {
                    car3d.models.build(car.id)
                    onGo(Route.Car3d(car.id))
                },
                onBack = back,
                modifier = modifier,
            )
        }
        is Route.ShareScan -> ShareScanScreen(car, units, rememberScanPdfSharer(car.name), onBack = back, modifier = modifier)
        is Route.LogbookEntry -> {
            var editing by rememberSaveable(page) { mutableStateOf<String?>(null) }
            val entry = remember(car.maintenance, page) { page.shownIn(car.maintenance) } ?: remember(editing) { editing?.let(::EntryName)?.entry }
            if (entry == null) {
                LaunchedEffect(page) { back() }
            } else {
                LogbookEntryScreen(
                    car.name,
                    entry,
                    units,
                    synced,
                    onEditing = { editing = if (it) entry.entryName.value else null },
                    onEdit = {
                        actions.onEdit(entry, it)
                        onGo(page.edited(entry, it.entry))
                    },
                    onDelete = {
                        back()
                        actions.onDelete(entry)
                    },
                    onBack = back,
                    modifier = modifier,
                    problems = car.fixProblems(),
                )
            }
        }
    }
}
