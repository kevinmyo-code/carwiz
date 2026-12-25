package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.otto.R
import app.otto.garage.FixPick
import app.otto.garage.FixProblem
import app.otto.garage.LogbookField
import app.otto.garage.LogbookForm
import app.otto.garage.LogbookFormRead
import app.otto.garage.LogbookWork
import app.otto.garage.edit
import app.otto.garage.mileageText
import app.otto.garage.mileageTooHigh
import app.otto.garage.read
import app.otto.garage.shown
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime

sealed interface LogbookStart {
    data object New : LogbookStart

    data class ServiceDone(val item: ServiceItem, val odometer: Miles?) : LogbookStart

    data class Edit(val entry: ServiceEntry) : LogbookStart
}

@Composable
fun LogbookEntrySheet(
    use: LogbookStart,
    today: LocalDate,
    units: Units,
    onSave: (LogbookFormRead.Ready) -> Unit,
    onDismiss: () -> Unit,
    lastOdometer: OdometerReading?,
    problems: List<FixProblem> = emptyList(),
) {
    val start = startForm(use, today, units)
    var day by rememberSaveable { mutableLongStateOf(start.day.toEpochDays()) }
    var words by rememberSaveable { mutableStateOf((start.work as? LogbookWork.Written)?.words.orEmpty()) }
    var mileage by rememberSaveable { mutableStateOf(start.mileage) }
    var cost by rememberSaveable { mutableStateOf(start.cost) }
    var doneBy by rememberSaveable { mutableStateOf(start.doneBy) }
    var note by rememberSaveable { mutableStateOf(start.note) }
    var detailed by rememberSaveable { mutableStateOf((use as? LogbookStart.Edit)?.entry?.details?.let { it != EntryDetails() } ?: false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var fixCode by rememberSaveable { mutableStateOf<String?>(null) }
    var fixKind by rememberSaveable { mutableStateOf<String?>(null) }
    val problem = problems.firstOrNull { it.code.value == fixCode }
    val kind = problem?.kinds?.firstOrNull { it.wire == fixKind }
    val chosen = LocalDate.fromEpochDays(day)
    val work = when (val fixed = start.work) {
        is LogbookWork.Written -> LogbookWork.Written(words)
        is LogbookWork.Listed -> fixed
    }
    val form = LogbookForm(chosen, work, mileage, cost, doneBy, note, problem?.let { FixPick(it.code, kind) })
    val read = (use as? LogbookStart.Edit)?.let { form.edit(it.entry, start, today, units) } ?: form.read(today, units)
    val wrong = (read as? LogbookFormRead.Wrong)?.fields.orEmpty()
    Sheet(
        label = stringResource(R.string.logbook),
        title = sheetTitle(use),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(
                stringResource(saveWord(use)),
                { (read as? LogbookFormRead.Ready)?.let(onSave) },
                Modifier.weight(1f),
                enabled = read is LogbookFormRead.Ready,
            )
        },
    ) {
        DayChoice(chosen, help = if (use is LogbookStart.Edit) null else stringResource(R.string.logbook_date_help), onPick = { picking = true })
        if (work is LogbookWork.Written) {
            Field(
                words,
                { words = it },
                label = stringResource(R.string.logbook_work),
                placeholder = stringResource(R.string.logbook_work_hint),
                singleLine = false,
                isError = LogbookField.Work in wrong && words.isNotBlank(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        val mileageWrong = LogbookField.Mileage in wrong
        Field(
            mileage,
            { mileage = it },
            label = stringResource(R.string.logbook_mileage),
            isError = mileageWrong,
            help = when {
                mileageWrong -> stringResource(R.string.logbook_mileage_wrong)
                mileageTooHigh(mileage, lastOdometer, units, Clock.System.now()) -> stringResource(R.string.odometer_far_above)
                else -> null
            },
            unit = units.distance.symbol,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        if (problems.isNotEmpty()) {
            FixChoice(problems, problem, kind, onProblem = { fixCode = it?.code?.value; fixKind = null }, onKind = { fixKind = it.wire })
        }
        if (detailed) {
            DetailFields(cost, doneBy, note, wrong, onCost = { cost = it }, onDoneBy = { doneBy = it }, onNote = { note = it })
        } else {
            QuietButton(stringResource(R.string.logbook_more_details), { detailed = true }, Modifier.wordsAtStart())
        }
    }
    if (picking) DayPicker(chosen, today, onPick = { day = it.toEpochDays(); picking = false }, onDismiss = { picking = false })
}

@Composable
private fun DetailFields(
    cost: String,
    doneBy: String,
    note: String,
    wrong: Set<LogbookField>,
    onCost: (String) -> Unit,
    onDoneBy: (String) -> Unit,
    onNote: (String) -> Unit,
) {
    val costWrong = LogbookField.Cost in wrong
    Field(
        cost,
        onCost,
        label = stringResource(R.string.logbook_cost),
        isError = costWrong,
        help = if (costWrong) stringResource(R.string.logbook_cost_wrong) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
    val doneByWrong = LogbookField.DoneBy in wrong
    Field(
        doneBy,
        onDoneBy,
        label = stringResource(R.string.logbook_done_by),
        placeholder = stringResource(R.string.logbook_done_by_hint),
        isError = doneByWrong,
        help = if (doneByWrong) stringResource(R.string.logbook_done_by_wrong) else null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    val noteWrong = LogbookField.Note in wrong
    Field(
        note,
        onNote,
        label = stringResource(R.string.logbook_note),
        placeholder = stringResource(R.string.logbook_note_hint),
        singleLine = false,
        isError = noteWrong,
        help = if (noteWrong) stringResource(R.string.logbook_note_wrong) else null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}

@Composable
private fun FixChoice(problems: List<FixProblem>, problem: FixProblem?, kind: RepairKind?, onProblem: (FixProblem?) -> Unit, onKind: (RepairKind) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(stringResource(R.string.logbook_fix_problem), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        FilterChips(listOf(null) + problems, problem, { it?.shown ?: stringResource(R.string.logbook_fix_none) }, onProblem)
        problem?.let { picked ->
            Text(stringResource(R.string.logbook_fix_kind), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            FilterChips(picked.kinds, kind, { it.shown }, onKind)
        }
    }
}

@Composable
private fun DayChoice(day: LocalDate, help: String?, onPick: () -> Unit) {
    val shown = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(day.toJavaLocalDate())
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(stringResource(R.string.logbook_date), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        SecondButton(shown, onPick, Modifier.fillMaxWidth())
        help?.let { Muted(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPicker(day: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val lastDay = utcMillis(today)
    val state = rememberDatePickerState(
        initialSelectedDateMillis = utcMillis(day),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= lastDay

            override fun isSelectableYear(year: Int) = year <= today.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            QuietButton(stringResource(R.string.done), { state.selectedDateMillis?.let { onPick(dayOf(it)) } ?: onDismiss() })
        },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onDismiss) },
    ) {
        DatePicker(state)
    }
}

@Composable
private fun sheetTitle(use: LogbookStart): String = when (use) {
    LogbookStart.New -> stringResource(R.string.logbook_new_entry)
    is LogbookStart.ServiceDone -> stringResource(itemName(use.item))
    is LogbookStart.Edit -> stringResource(R.string.entry_edit)
}

@StringRes
private fun saveWord(use: LogbookStart): Int = when (use) {
    LogbookStart.New -> R.string.logbook_save
    is LogbookStart.ServiceDone -> R.string.logbook_log_it
    is LogbookStart.Edit -> R.string.entry_save_changes
}

@Composable
private fun startForm(use: LogbookStart, today: LocalDate, units: Units): LogbookForm = when (use) {
    LogbookStart.New -> LogbookForm.blank(today)
    is LogbookStart.ServiceDone -> LogbookForm.serviceDone(use.item, today, use.odometer, units)
    is LogbookStart.Edit -> editForm(use.entry, units)
}

@Composable
private fun editForm(entry: ServiceEntry, units: Units): LogbookForm = LogbookForm(
    day = when (val done = entry.done) {
        is DoneWhen.On -> done.day
        is DoneWhen.About -> done.roughly.toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
    work = LogbookWork.Written(workText(entry.work)),
    mileage = mileageText(entry.mileage, units),
    cost = entry.details.cost?.let(::costFieldText).orEmpty(),
    doneBy = entry.details.doneBy?.text.orEmpty(),
    note = entry.details.note?.text.orEmpty(),
)

private fun utcMillis(day: LocalDate): Long = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun dayOf(utcMillis: Long): LocalDate = Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.UTC).date
