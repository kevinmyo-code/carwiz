package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.LogbookFormRead
import app.otto.garage.MaintenanceSummary
import app.otto.garage.SavedCar
import app.otto.garage.fixProblems
import app.otto.garage.logbook
import app.otto.garage.serviceDue
import app.otto.garage.summary
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.ServiceDue
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun MaintenanceScreen(
    car: SavedCar,
    units: Units,
    onLog: (LogbookFormRead.Ready) -> Unit,
    onOdometer: (Miles) -> Unit,
    onOpenLogbook: () -> Unit,
    onOpenIntervals: () -> Unit,
    onOpenShare: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var logging by rememberSaveable { mutableStateOf(false) }
    var ticked by rememberSaveable { mutableStateOf<ServiceItem?>(null) }
    var reading by rememberSaveable { mutableStateOf(false) }
    val due = remember(car) { car.serviceDue(Clock.System.now()) }
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.maintenance), line = car.name)
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            item { MaintenanceStatus(due.summary(), units) }
            item { OdometerBlock(car, units, onUpdate = { reading = true }) }
            item { UpcomingService(due, units, ticked, onTick = { ticked = it }, onAdd = { logging = true }) }
            item {
                ListBlock {
                    OpenRow(stringResource(R.string.logbook), entryCount(remember(car) { car.logbook(TimeZone.currentSystemDefault()).size }), onOpenLogbook)
                    Rule()
                    OpenRow(stringResource(R.string.service_intervals), stringResource(R.string.maintenance_intervals_line), onOpenIntervals)
                    Rule()
                    OpenRow(stringResource(R.string.share_history), stringResource(R.string.share_history_line), onOpenShare)
                }
            }
        }
    }
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    if (reading) OdometerSheet(car.odometers.lastRead, units, onSave = { onOdometer(it); reading = false }, onDismiss = { reading = false })
    if (logging) LogbookEntrySheet(LogbookStart.New, today, units, onSave = { onLog(it); logging = false }, onDismiss = { logging = false }, car.odometers.lastRead, car.fixProblems())
    ticked?.let { item ->
        LogbookEntrySheet(LogbookStart.ServiceDone(item, car.odometers.current?.miles), today, units, onSave = { onLog(it); ticked = null }, onDismiss = { ticked = null }, car.odometers.lastRead)
    }
}

@Composable
private fun MaintenanceStatus(summary: MaintenanceSummary, units: Units) = when (summary) {
    MaintenanceSummary.NoRecords -> StatusBlock(StatusTone.Plain, stringResource(R.string.maintenance_no_records))
    is MaintenanceSummary.Logged -> StatusBlock(
        tone = if (summary.needsWork()) StatusTone.Alert else StatusTone.Plain,
        word = summaryWord(summary),
        line = stringResource(R.string.maintenance_next, stringResource(dueName(summary.next.item)), dueLine(summary.next, units)),
    )
}

fun MaintenanceSummary.Logged.needsWork(): Boolean = overdue + dueSoon > 0

@Composable
fun summaryWord(summary: MaintenanceSummary.Logged): String = when {
    summary.overdue > 0 && summary.dueSoon > 0 -> stringResource(R.string.maintenance_overdue_and_due, summary.overdue, summary.dueSoon)
    summary.overdue > 0 -> stringResource(R.string.maintenance_overdue, summary.overdue)
    summary.dueSoon > 0 -> stringResource(R.string.maintenance_due, summary.dueSoon)
    else -> stringResource(R.string.maintenance_nothing_due)
}

@Composable
private fun UpcomingService(due: List<ServiceDue>, units: Units, ticked: ServiceItem?, onTick: (ServiceItem) -> Unit, onAdd: () -> Unit) {
    ListBlock(head = stringResource(R.string.maintenance_upcoming)) {
        Ruled(due) { row ->
            ServiceDueRow(row, units) {
                TickBox(row.item == ticked, stringResource(R.string.maintenance_mark_done, stringResource(dueName(row.item))), onTick = { onTick(row.item) })
            }
        }
        SecondButton(stringResource(R.string.logbook_add), onAdd, Modifier.fillMaxWidth().padding(top = OttoSpace.near, bottom = OttoSpace.row))
    }
}

@Composable
private fun entryCount(entries: Int): String =
    if (entries == 0) stringResource(R.string.logbook_no_entries) else pluralStringResource(R.plurals.logbook_entries, entries, entries)

@PreviewLightDark
@Composable
private fun MaintenancePreview() {
    OttoTheme {
        MaintenanceScreen(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            units = Units.UsCustomary,
            onLog = {},
            onOdometer = {},
            onOpenLogbook = {},
            onOpenIntervals = {},
            onOpenShare = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
