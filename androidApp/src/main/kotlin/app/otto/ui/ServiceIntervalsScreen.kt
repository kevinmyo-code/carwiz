package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.IntervalField
import app.otto.garage.IntervalForm
import app.otto.garage.IntervalFormRead
import app.otto.garage.SavedCar
import app.otto.model.ServiceInterval
import app.otto.garage.intervalForms
import app.otto.garage.intervals
import app.otto.garage.read
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val FormsSaver = listSaver<Map<ServiceItem, IntervalForm>, String>(
    save = { forms -> ServiceItem.entries.flatMap { forms.getValue(it).run { listOf(every, orEvery) } } },
    restore = { saved -> ServiceItem.entries.withIndex().associate { (at, item) -> item to IntervalForm(saved[2 * at], saved[2 * at + 1]) } },
)

private val NUMBER_KEYS = KeyboardOptions(keyboardType = KeyboardType.Number)

@Composable
fun ServiceIntervalsScreen(car: SavedCar, units: Units, onSave: (Map<ServiceItem, ServiceInterval>) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var forms by rememberSaveable(stateSaver = FormsSaver) { mutableStateOf(car.maintenance.intervalForms(units)) }
    val intervals = forms.intervals(units)
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.service_intervals), line = car.name)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            Text(stringResource(R.string.intervals_line), Modifier.padding(horizontal = OttoSpace.row), style = OttoTheme.type.body, color = OttoTheme.colors.muted)
            ServiceItem.entries.forEach { item ->
                IntervalBlock(item, forms.getValue(item), units, onChange = { forms = forms + (item to it) })
            }
        }
        Foot {
            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                MainButton(stringResource(R.string.intervals_save), { intervals?.let(onSave) }, Modifier.fillMaxWidth(), enabled = intervals != null)
            }
        }
    }
}

@Composable
private fun IntervalBlock(item: ServiceItem, form: IntervalForm, units: Units, onChange: (IntervalForm) -> Unit) {
    val read = form.read(units)
    val wrong = (read as? IntervalFormRead.Wrong)?.fields.orEmpty()
    val empty = read == IntervalFormRead.Empty
    Block(head = stringResource(dueName(item)), spacing = OttoSpace.near) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(OttoSpace.gutter),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
            maxItemsInEachRow = tilesInARow(),
        ) {
            Field(
                form.every,
                { onChange(form.copy(every = it)) },
                Modifier.weight(1f),
                label = stringResource(R.string.intervals_every),
                isError = empty || IntervalField.Every in wrong,
                unit = units.distance.symbol,
                keyboardOptions = NUMBER_KEYS,
            )
            Field(
                form.orEvery,
                { onChange(form.copy(orEvery = it)) },
                Modifier.weight(1f),
                label = stringResource(R.string.intervals_or_every),
                isError = empty || IntervalField.OrEvery in wrong,
                unit = stringResource(R.string.intervals_months),
                keyboardOptions = NUMBER_KEYS,
            )
        }
        intervalHelp(read, units)?.let { Muted(it) }
    }
}

@Composable
private fun intervalHelp(read: IntervalFormRead, units: Units): String? = when (read) {
    is IntervalFormRead.Ready -> null
    IntervalFormRead.Empty -> stringResource(R.string.intervals_empty)
    is IntervalFormRead.Wrong -> listOfNotNull(
        ServiceInterval.MILES.let { stringResource(R.string.intervals_every_wrong, distanceText(Miles(it.first), units), distanceText(Miles(it.last), units)) }
            .takeIf { IntervalField.Every in read.fields },
        stringResource(R.string.intervals_months_wrong, ServiceInterval.MONTHS.first, ServiceInterval.MONTHS.last).takeIf { IntervalField.OrEvery in read.fields },
    ).joinToString(" ")
}

@PreviewLightDark
@Composable
private fun ServiceIntervalsPreview() {
    OttoTheme {
        ServiceIntervalsScreen(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            units = Units.UsCustomary,
            onSave = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
