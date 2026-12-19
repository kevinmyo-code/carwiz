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
import app.otto.garage.LogbookRow
import app.otto.garage.SavedCar
import app.otto.garage.logbook
import app.otto.model.CarId
import app.otto.model.ServiceEntry
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun LogbookScreen(
    car: SavedCar,
    units: Units,
    onLog: (ServiceEntry) -> Unit,
    onOpen: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var logging by rememberSaveable { mutableStateOf(false) }
    val rows = remember(car) { car.logbook() }
    val entries = car.maintenance.entries
    val onPage = Modifier.padding(horizontal = OttoSpace.section - OttoSpace.row)
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.logbook), line = car.name)
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                    if (entries.isNotEmpty()) Muted(pluralStringResource(R.plurals.logbook_count, entries.size, entries.size), onPage)
                    SecondButton(stringResource(R.string.logbook_add), { logging = true }, Modifier.fillMaxWidth())
                }
            }
            item {
                if (rows.isEmpty()) {
                    Muted(stringResource(R.string.logbook_empty), onPage)
                } else {
                    ListBlock { Ruled(rows) { LogbookLine(it, units, onOpen = { onOpen(entries.indexOf(it)) }) } }
                }
            }
        }
    }
    if (logging) LogbookEntrySheet(null, Clock.System.todayIn(TimeZone.currentSystemDefault()), units, onSave = { onLog(it); logging = false }, onDismiss = { logging = false })
}

@Composable
private fun LogbookLine(row: LogbookRow, units: Units, onOpen: (ServiceEntry) -> Unit) = when (row) {
    is LogbookRow.Service -> LogRow(doneText(row.entry.done), workText(row.entry.work), row.entry.mileage, units, onOpen = { onOpen(row.entry) })
    is LogbookRow.Clear -> LogRow(dayText(row.clear.at), stringResource(clearName(row.clear.end)), row.clear.miles, units)
}

@PreviewLightDark
@Composable
private fun LogbookPreview() {
    OttoTheme {
        LogbookScreen(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            units = Units.UsCustomary,
            onLog = {},
            onOpen = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
