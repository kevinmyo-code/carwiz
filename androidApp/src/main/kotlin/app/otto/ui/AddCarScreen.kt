package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.CarForm
import app.otto.garage.FormField
import app.otto.garage.ScanState
import app.otto.garage.wrong
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private const val NAME_MOST = 24

private val NO_FORM = CarForm(name = "", vin = "", make = "", model = "", year = "", engine = "", fuel = null, odometer = "")

@Composable
fun AddCarScreen(
    units: Units,
    scan: ScanState,
    scanActions: ScanActions,
    onAdd: (CarForm) -> Unit,
    onNotMine: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    vinInGarage: (CarForm) -> Boolean = { false },
) {
    var form by rememberSaveable(stateSaver = CarFormSaver) { mutableStateOf(NO_FORM) }
    var sent by rememberSaveable { mutableStateOf(false) }
    val wrong = form.wrong()
    val known = vinInGarage(form)
    Column(modifier) {
        FormTopBar(stringResource(R.string.add_car_bar), stringResource(R.string.add_car_by_hand), onBack)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            FormHeadline(stringResource(R.string.add_car_title))
            ScanPanel(scan, scanActions)
            Block(head = stringResource(R.string.add_car_needs), note = stringResource(R.string.add_car_leave_empty), spacing = OttoSpace.gutter) {
                VinField(
                    form.vin,
                    { form = form.copy(vin = it) },
                    help = stringResource(if (known) R.string.vin_in_garage else if (FormField.Vin in wrong) R.string.vin_invalid else R.string.vin_help),
                    isError = FormField.Vin in wrong || known,
                    label = stringResource(R.string.vin_optional),
                )
                CarFields(form, wrong, onChange = { form = it })
                OdometerField(form, wrong, units, onChange = { form = it })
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
            onNotMine?.let { ListBlock { OpenRow(stringResource(R.string.another_car), stringResource(R.string.another_car_line), it) } }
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

@PreviewLightDark
@Composable
private fun AddCarPreview() {
    OttoTheme {
        AddCarScreen(Units.UsCustomary, ScanState.Idle, ScanActions({}, {}, {}, {}, {}), onAdd = {}, onNotMine = {}, onBack = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))
    }
}
