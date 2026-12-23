package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.otto.R
import app.otto.garage.CarForm
import app.otto.garage.FormField
import app.otto.garage.wrong
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val FORM_FUELS = listOf(Fuel.Gasoline, Fuel.Diesel, Fuel.Hybrid, Fuel.Electric)

val CarFormSaver = listSaver<CarForm, String>(
    save = { listOf(it.name, it.vin, it.make, it.model, it.year, it.engine, it.fuel?.name.orEmpty(), it.odometer) },
    restore = { CarForm(it[0], it[1], it[2], it[3], it[4], it[5], Fuel.entries.firstOrNull { fuel -> fuel.name == it[6] }, it[7]) },
)

private val WORD_KEYS = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
private val NUMBER_KEYS = KeyboardOptions(keyboardType = KeyboardType.Number)
private val DECIMAL_KEYS = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
fun FormTopBar(title: String, line: String, onBack: () -> Unit) {
    TopBar(onBack) {
        Column(Modifier.weight(1f).padding(start = OttoSpace.tight)) {
            Text(title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Muted(line)
        }
    }
}

@Composable
fun FormHeadline(text: String) {
    Text(
        text,
        Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.near).semantics { heading() },
        style = OttoTheme.type.state,
        color = OttoTheme.colors.ink,
    )
}

@Composable
fun CarFields(form: CarForm, wrong: Set<FormField>, onChange: (CarForm) -> Unit) {
    FormTextField(form.make, { onChange(form.copy(make = it)) }, R.string.detail_make, R.string.make_help, keys = WORD_KEYS)
    FormTextField(form.model, { onChange(form.copy(model = it)) }, R.string.detail_model, R.string.model_help, keys = WORD_KEYS)
    FormTextField(form.year, { onChange(form.copy(year = it)) }, R.string.detail_year, R.string.year_help, R.string.year_wrong, FormField.Year in wrong, NUMBER_KEYS)
    FormTextField(form.engine, { onChange(form.copy(engine = it)) }, R.string.detail_engine, R.string.engine_help, R.string.engine_wrong, FormField.Engine in wrong, DECIMAL_KEYS, unit = stringResource(R.string.engine_unit))
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(stringResource(R.string.fuel_type), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        form.fuel?.takeIf { it !in FORM_FUELS }?.let { Text(stringResource(fuelName(it)), style = OttoTheme.type.lead, color = OttoTheme.colors.ink) }
        SegmentedChoice(FORM_FUELS, form.fuel, word = { stringResource(fuelName(it)) }, onPick = { onChange(form.copy(fuel = it)) })
    }
}

@Composable
fun OdometerField(form: CarForm, wrong: Set<FormField>, units: Units, onChange: (CarForm) -> Unit, @StringRes help: Int? = null) {
    FormTextField(form.odometer, { onChange(form.copy(odometer = it)) }, R.string.detail_odometer, help, R.string.odometer_wrong, FormField.Odometer in wrong, NUMBER_KEYS, unit = units.distance.symbol)
}

@Composable
fun FormTextField(
    value: String,
    onChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes help: Int?,
    @StringRes wrongHelp: Int? = null,
    isWrong: Boolean = false,
    keys: KeyboardOptions,
    unit: String? = null,
    textStyle: TextStyle = OttoTheme.type.lead,
) {
    val shownHelp = if (isWrong) wrongHelp else help
    Field(
        value = value,
        onValueChange = onChange,
        label = stringResource(label),
        isError = isWrong,
        help = shownHelp?.let { stringResource(it) },
        unit = unit,
        textStyle = textStyle,
        keyboardOptions = keys,
    )
}
