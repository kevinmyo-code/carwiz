package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.garage.DriveDay
import app.otto.garage.DriveFigure
import app.otto.garage.DriveHistory
import app.otto.garage.DriveHistoryPage
import app.otto.garage.RecordedDrive
import app.otto.garage.driveFigure
import app.otto.garage.readingName
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun DriveHistoryRoute(car: CarId, open: (CarId, LocalDate?) -> DriveHistoryPage, units: Units, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var picked by rememberSaveable(car.value) { mutableStateOf<String?>(null) }
    var reading by rememberSaveable(car.value) { mutableStateOf<LivePid?>(null) }
    val page = remember(car) { open(car, picked?.let(LocalDate::parse)) }
    val history by page.state.collectAsStateWithLifecycle()
    LaunchedEffect(page) {
        val kept = reading ?: return@LaunchedEffect
        page.state.first { it is DriveHistory.Shown }
        page.pick(kept)
    }
    DriveHistoryScreen(
        history,
        units,
        onPickDay = { day ->
            picked = day.toString()
            page.pick(day)
        },
        onPickReading = { pid ->
            reading = pid
            page.pick(pid)
        },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun DriveHistoryScreen(
    history: DriveHistory,
    units: Units,
    onPickDay: (LocalDate) -> Unit,
    onPickReading: (LivePid) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.drive_history), line = stringResource(R.string.drive_history_line))
        LoadRoom(history is DriveHistory.Loading, Modifier.fillMaxWidth().weight(1f), placeholder = Modifier.padding(horizontal = OttoSpace.row)) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
                verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
            ) {
                when (history) {
                    DriveHistory.Loading -> Unit
                    DriveHistory.NoDrives -> item { Block { Text(stringResource(R.string.drive_history_empty), style = OttoTheme.type.body, color = OttoTheme.colors.ink) } }
                    is DriveHistory.Shown -> {
                        item { DayButton(history.day.date, onClick = { picking = true }) }
                        item { DayBlock(history, units, onPickReading) }
                        item { DrivesBlock(history.day, units) }
                    }
                }
            }
        }
    }
    if (picking && history is DriveHistory.Shown) {
        DriveCalendarSheet(
            history.days,
            history.day.date,
            today,
            onPick = {
                picking = false
                onPickDay(it)
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun DayButton(date: LocalDate, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = OttoSize.picker)
            .background(OttoTheme.colors.card, OttoTheme.shapes.button)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = OttoSize.pickerStart, end = OttoSize.pickerEnd),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.near),
    ) {
        Text(dayAndDate(date), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Icon(OttoIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(OttoSize.pickerChevron), tint = OttoTheme.colors.ink)
    }
}

@Composable
private fun DayBlock(history: DriveHistory.Shown, units: Units, onPickReading: (LivePid) -> Unit) {
    val day = history.day
    val chart = remember(history) { history.chart }
    Block(head = pluralStringResource(R.plurals.drive_history_day, day.drives.size, weekday(day.date), day.drives.size), spacing = OttoSpace.gutter) {
        ReadingChips(day.readings, history.reading, onPickReading)
        history.reading?.let { reading -> day.average(reading)?.let { AverageFigure(driveFigure(reading, it, units)) } }
        chart?.let { DriveChartView(it) }
        if (chart?.marks?.isNotEmpty() == true) CodeSetLegend(stringResource(R.string.drive_history_code_set))
        if (day.unreadable > 0) Muted(pluralStringResource(R.plurals.drive_history_unreadable, day.unreadable, day.unreadable))
    }
}

@Composable
private fun ReadingChips(readings: List<LivePid>, picked: LivePid?, onPick: (LivePid) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        readings.forEach { reading ->
            val on = reading == picked
            Text(
                readingName(reading),
                Modifier
                    .heightIn(min = OttoSize.button)
                    .clip(OttoTheme.shapes.button)
                    .background(if (on) OttoTheme.colors.ink else OttoTheme.colors.sunk)
                    .selectable(selected = on, role = Role.Tab) { onPick(reading) }
                    .padding(horizontal = OttoSize.buttonPadding)
                    .wrapContentHeight(),
                style = OttoTheme.type.button,
                color = if (on) OttoTheme.colors.onInk else OttoTheme.colors.ink,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AverageFigure(figure: DriveFigure) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(figure.value, style = OttoTheme.type.figure, color = OttoTheme.colors.ink)
        Text(stringResource(R.string.drive_history_average, figure.unit), Modifier.padding(bottom = OttoSpace.tight), style = OttoTheme.type.subtitle, color = OttoTheme.colors.muted)
    }
}

@Composable
private fun DrivesBlock(day: DriveDay, units: Units) {
    ListBlock {
        Ruled(day.drives) { DriveRow(it, units) }
    }
}

@Composable
private fun DriveRow(drive: RecordedDrive, units: Units) {
    Column(Modifier.fillMaxWidth().heightIn(min = OttoSize.listRow).padding(vertical = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
        Text(stringResource(R.string.drive_times, clockTime(drive.started), clockTime(drive.ended)), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Muted(driveLength(drive, units))
        drive.codesSet.forEach { set ->
            Text(stringResource(R.string.drive_code_set, set.code.value, clockTime(set.at)), style = OttoTheme.type.label, color = OttoTheme.colors.fault)
        }
    }
}
