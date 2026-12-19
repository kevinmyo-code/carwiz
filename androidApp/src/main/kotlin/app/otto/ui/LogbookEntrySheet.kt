package app.otto.ui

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
import app.otto.garage.LogbookField
import app.otto.garage.LogbookForm
import app.otto.garage.LogbookFormRead
import app.otto.garage.read
import app.otto.model.ServiceEntry
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime

@Composable
fun LogbookEntrySheet(today: LocalDate, units: Units, onSave: (ServiceEntry) -> Unit, onDismiss: () -> Unit) {
    var day by rememberSaveable { mutableLongStateOf(today.toEpochDays()) }
    var work by rememberSaveable { mutableStateOf("") }
    var mileage by rememberSaveable { mutableStateOf("") }
    var picking by rememberSaveable { mutableStateOf(false) }
    val chosen = LocalDate.fromEpochDays(day)
    val read = LogbookForm(chosen, work, mileage).read(today, units)
    val wrong = (read as? LogbookFormRead.Wrong)?.fields.orEmpty()
    Sheet(
        label = stringResource(R.string.logbook),
        title = stringResource(R.string.logbook_new_entry),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.logbook_save), { (read as? LogbookFormRead.Ready)?.let { onSave(it.entry) } }, Modifier.weight(1f), enabled = read is LogbookFormRead.Ready)
        },
    ) {
        DayChoice(chosen, onPick = { picking = true })
        Field(
            work,
            { work = it },
            label = stringResource(R.string.logbook_work),
            placeholder = stringResource(R.string.logbook_work_hint),
            singleLine = false,
            isError = LogbookField.Work in wrong && work.isNotBlank(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        val mileageWrong = LogbookField.Mileage in wrong
        Field(
            mileage,
            { mileage = it },
            label = stringResource(R.string.logbook_mileage),
            isError = mileageWrong,
            help = if (mileageWrong) stringResource(R.string.logbook_mileage_wrong) else null,
            unit = units.distance.symbol,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
    if (picking) DayPicker(chosen, today, onPick = { day = it.toEpochDays(); picking = false }, onDismiss = { picking = false })
}

@Composable
private fun DayChoice(day: LocalDate, onPick: () -> Unit) {
    val shown = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(day.toJavaLocalDate())
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(stringResource(R.string.logbook_date), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        SecondButton(shown, onPick, Modifier.fillMaxWidth())
        Muted(stringResource(R.string.logbook_date_help))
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

private fun utcMillis(day: LocalDate): Long = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun dayOf(utcMillis: Long): LocalDate = Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.UTC).date
