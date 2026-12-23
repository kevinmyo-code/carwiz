package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.CarForm
import app.otto.garage.SavedCar
import app.otto.garage.criticalGaps
import app.otto.garage.detailsForm
import app.otto.garage.reportsNoOdometer
import app.otto.garage.wrongSince
import app.otto.model.CriticalDetail
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import kotlin.time.Clock

@Composable
fun EditDetailsScreen(car: SavedCar, units: Units, onSave: (start: CarForm, form: CarForm) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val start by rememberSaveable(stateSaver = CarFormSaver) { mutableStateOf(car.detailsForm()) }
    var form by rememberSaveable(stateSaver = CarFormSaver) { mutableStateOf(start) }
    val gaps = remember(car) { car.criticalGaps(Clock.System.now()) }
    val asksOdometer = car.odometers.current == null || gaps.any { it.detail == CriticalDetail.Odometer }
    val wrong = form.wrongSince(start)
    Column(modifier) {
        FormTopBar(stringResource(R.string.details_title), car.name, onBack)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            FormHeadline(if (gaps.isEmpty()) stringResource(R.string.details_all_known) else pluralStringResource(R.plurals.details_missing, gaps.size, gaps.size))
            Block(
                head = stringResource(if (gaps.isEmpty()) R.string.details_told else R.string.add_car_needs),
                note = stringResource(R.string.add_car_leave_empty),
                spacing = OttoSpace.gutter,
            ) {
                CarFields(form, wrong, onChange = { form = it })
                if (asksOdometer) OdometerField(form, wrong, units, onChange = { form = it }, help = R.string.odometer_not_reported.takeIf { car.reportsNoOdometer })
            }
        }
        Foot {
            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                MainButton(stringResource(R.string.save), { onSave(start, form) }, Modifier.fillMaxWidth(), enabled = wrong.isEmpty())
            }
        }
    }
}
