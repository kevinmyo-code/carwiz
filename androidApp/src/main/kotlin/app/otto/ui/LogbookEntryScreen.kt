package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.FixProblem
import app.otto.garage.LogbookFormRead
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private enum class EntrySheet { Edit, Delete }

@Composable
fun LogbookEntryScreen(
    carName: String,
    entry: ServiceEntry,
    units: Units,
    synced: Boolean,
    onEditing: (Boolean) -> Unit,
    onEdit: (LogbookFormRead.Ready) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    problems: List<FixProblem> = emptyList(),
    lastOdometer: OdometerReading? = null,
) {
    var sheet by rememberSaveable { mutableStateOf<EntrySheet?>(null) }
    LaunchedEffect(sheet) { onEditing(sheet == EntrySheet.Edit) }
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(workText(entry.work), line = carName)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            EntryTiles(entry, units)
            entry.details.doneBy?.let { DetailBlock(stringResource(R.string.logbook_done_by), it.text) }
            entry.details.note?.let { DetailBlock(stringResource(R.string.logbook_note), it.text) }
            Muted(stringResource(addedBy(entry.source)), Modifier.padding(horizontal = OttoSpace.section - OttoSpace.row))
            SecondButton(stringResource(R.string.entry_edit), { sheet = EntrySheet.Edit }, Modifier.fillMaxWidth())
            SecondButton(stringResource(R.string.entry_delete), { sheet = EntrySheet.Delete }, Modifier.fillMaxWidth())
        }
    }
    when (sheet) {
        EntrySheet.Edit -> LogbookEntrySheet(
            LogbookStart.Edit(entry),
            Clock.System.todayIn(TimeZone.currentSystemDefault()),
            units,
            onSave = { onEdit(it); sheet = null },
            onDismiss = { sheet = null },
            lastOdometer = lastOdometer,
            problems = problems,
        )
        EntrySheet.Delete -> DeleteSheet(
            title = stringResource(R.string.entry_delete_title),
            body = stringResource(R.string.entry_delete_body),
            onDelete = { sheet = null; onDelete() },
            onDismiss = { sheet = null },
            label = stringResource(R.string.logbook),
            keep = stringResource(R.string.entry_keep),
            secondBody = stringResource(R.string.delete_on_all_phones).takeIf { synced },
        )
        null -> Unit
    }
}

@Composable
private fun EntryTiles(entry: ServiceEntry, units: Units) {
    val tiles = listOfNotNull(
        stringResource(R.string.logbook_date) to doneText(entry.done),
        entry.mileage?.let { stringResource(R.string.logbook_mileage) to distanceText(it, units) },
        entry.details.cost?.let { stringResource(R.string.logbook_cost) to costText(it) },
    )
    tiles.chunked(tilesInARow()).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
            row.forEach { (label, value) -> Tile(label, value, OttoTheme.type.subtitle, onClick = null, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DetailBlock(head: String, text: String) {
    Block(head = head) { Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
}


@PreviewLightDark
@Composable
private fun LogbookEntryPreview() {
    OttoTheme {
        LogbookEntryScreen(
            carName = "Daily driver",
            entry = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(LocalDate(2026, 11, 2)), Miles(63_000), EntrySource.App),
            units = Units.UsCustomary,
            synced = false,
            onEditing = {},
            onEdit = {},
            onDelete = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
