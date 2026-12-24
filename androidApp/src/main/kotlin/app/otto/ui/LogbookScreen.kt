package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import app.otto.garage.EntryName
import app.otto.garage.LogbookFilter
import app.otto.garage.LogbookFormRead
import app.otto.garage.SavedCar
import app.otto.garage.entryName
import app.otto.garage.fixProblems
import app.otto.garage.logbook
import app.otto.garage.table
import app.otto.model.CarId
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
    onLog: (LogbookFormRead.Ready) -> Unit,
    onOpen: (EntryName) -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var logging by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(LogbookFilter.All) }
    val zone = TimeZone.currentSystemDefault()
    val today = Clock.System.todayIn(zone)
    val rows = remember(car, zone) { car.logbook(zone) }
    val table = remember(rows, filter) { rows.table(filter, today.year, zone) }
    val onPage = Modifier.padding(horizontal = OttoSpace.section - OttoSpace.row)
    Column(modifier) {
        TopBar(onBack) {
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onShare) {
                Icon(OttoIcons.Share, contentDescription = stringResource(R.string.share_history), tint = OttoTheme.colors.ink)
            }
        }
        ScreenTitle(stringResource(R.string.logbook), line = titleLine(car.name, rows.size))
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            if (rows.isNotEmpty()) item { FilterChips(LogbookFilter.entries, filter, { filterName(it) }, { filter = it }, onPage) }
            item {
                when {
                    rows.isEmpty() -> Muted(stringResource(R.string.logbook_empty), onPage)
                    table.lines.isEmpty() -> Muted(stringResource(filterEmpty(filter)), onPage)
                    else -> LogbookTableBlock(table, units, onOpen = { onOpen(it.entryName) })
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
                    MainButton(stringResource(R.string.logbook_add), { logging = true }, Modifier.fillMaxWidth())
                    Muted(stringResource(R.string.logbook_hint), onPage)
                }
            }
        }
    }
    if (logging) LogbookEntrySheet(LogbookStart.New, today, units, onSave = { onLog(it); logging = false }, onDismiss = { logging = false }, car.odometers.lastRead, car.fixProblems())
}

@Composable
private fun titleLine(carName: String, entries: Int): String =
    if (entries == 0) carName else stringResource(R.string.logbook_title_line, carName, pluralStringResource(R.plurals.logbook_entries, entries, entries))

@Composable
private fun filterName(filter: LogbookFilter): String = stringResource(
    when (filter) {
        LogbookFilter.All -> R.string.logbook_filter_all
        LogbookFilter.Service -> R.string.logbook_filter_service
        LogbookFilter.Codes -> R.string.logbook_filter_codes
    },
)

private fun filterEmpty(filter: LogbookFilter): Int = when (filter) {
    LogbookFilter.All -> R.string.logbook_empty
    LogbookFilter.Service -> R.string.logbook_no_service
    LogbookFilter.Codes -> R.string.logbook_no_codes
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
            onShare = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
