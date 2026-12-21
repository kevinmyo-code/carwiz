package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.CarForm
import app.otto.garage.FormField
import app.otto.garage.wrong
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private const val NAME_MOST = 24

private val FORM_FUELS = listOf(Fuel.Gasoline, Fuel.Diesel, Fuel.Hybrid, Fuel.Electric)

private val NO_FORM = CarForm(name = "", vin = "", make = "", model = "", year = "", engine = "", fuel = null, odometer = "")

private val FormSaver = listSaver<CarForm, String>(
    save = { listOf(it.name, it.vin, it.make, it.model, it.year, it.engine, it.fuel?.name.orEmpty(), it.odometer) },
    restore = { CarForm(it[0], it[1], it[2], it[3], it[4], it[5], Fuel.entries.firstOrNull { fuel -> fuel.name == it[6] }, it[7]) },
)

@Composable
fun AddCarScreen(units: Units, onAdd: (CarForm) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vinInGarage: (CarForm) -> Boolean = { false }) {
    var form by rememberSaveable(stateSaver = FormSaver) { mutableStateOf(NO_FORM) }
    var sent by rememberSaveable { mutableStateOf(false) }
    val wrong = form.wrong()
    val known = vinInGarage(form)
    Column(modifier) {
        TopBar(onBack) {
            Column(Modifier.weight(1f).padding(start = OttoSpace.tight)) {
                Text(stringResource(R.string.add_car_bar), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
                Muted(stringResource(R.string.add_car_by_hand))
            }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            Text(
                stringResource(R.string.add_car_title),
                Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.near).semantics { heading() },
                style = OttoTheme.type.state,
                color = OttoTheme.colors.ink,
            )
            Block(head = stringResource(R.string.add_car_needs), note = stringResource(R.string.add_car_leave_empty), spacing = OttoSpace.gutter) {
                DetailFields(form, wrong, known, units, onChange = { form = it })
            }
            Block {
                Field(
                    value = form.name,
                    onValueChange = { form = form.copy(name = it.take(NAME_MOST)) },
                    label = stringResource(R.string.car_name_optional),
                    help = stringResource(R.string.car_name_help),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
            }
        }
        Foot {
            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                MainButton(
                    stringResource(R.string.add_car),
                    {
                        if (!sent) {
                            sent = true
                            onAdd(form)
                        }
                    },
                    Modifier.fillMaxWidth(),
                    enabled = wrong.isEmpty() && !known && !sent,
                )
            }
        }
    }
}

@Composable
private fun DetailFields(form: CarForm, wrong: Set<FormField>, vinInGarage: Boolean, units: Units, onChange: (CarForm) -> Unit) {
    FormTextField(
        form.vin,
        { onChange(form.copy(vin = it)) },
        R.string.vin_optional,
        R.string.vin_help,
        if (vinInGarage) R.string.vin_in_garage else R.string.vin_invalid,
        FormField.Vin in wrong || vinInGarage,
        VIN_KEYS,
        textStyle = OttoTheme.type.code,
    )
    FormTextField(form.make, { onChange(form.copy(make = it)) }, R.string.detail_make, R.string.make_help, keys = WORD_KEYS)
    FormTextField(form.model, { onChange(form.copy(model = it)) }, R.string.detail_model, R.string.model_help, keys = WORD_KEYS)
    FormTextField(form.year, { onChange(form.copy(year = it)) }, R.string.detail_year, R.string.year_help, R.string.year_wrong, FormField.Year in wrong, NUMBER_KEYS)
    FormTextField(form.engine, { onChange(form.copy(engine = it)) }, R.string.detail_engine, R.string.engine_help, R.string.engine_wrong, FormField.Engine in wrong, DECIMAL_KEYS, unit = stringResource(R.string.engine_unit))
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(stringResource(R.string.fuel_type), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        SegmentedChoice(FORM_FUELS, form.fuel, word = { stringResource(fuelName(it)) }, onPick = { onChange(form.copy(fuel = it)) })
    }
    FormTextField(form.odometer, { onChange(form.copy(odometer = it)) }, R.string.detail_odometer, null, R.string.odometer_wrong, FormField.Odometer in wrong, NUMBER_KEYS, unit = units.distance.symbol)
}

private val VIN_KEYS = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)
private val WORD_KEYS = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
private val NUMBER_KEYS = KeyboardOptions(keyboardType = KeyboardType.Number)
private val DECIMAL_KEYS = KeyboardOptions(keyboardType = KeyboardType.Decimal)

@Composable
private fun FormTextField(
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

@PreviewLightDark
@Composable
private fun AddCarPreview() {
    OttoTheme {
        AddCarScreen(Units.UsCustomary, onAdd = {}, onBack = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))
    }
}
