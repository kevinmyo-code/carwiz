package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.DecodeWarning
import app.otto.garage.LookupProblem
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.OdometerReading
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun CarDetailsSection(car: SavedCar, units: Units, onRename: () -> Unit, modifier: Modifier = Modifier, now: Instant = Clock.System.now()) {
    val decode = car.decode
    Section(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SectionTitle(stringResource(R.string.car_details))
            if (decode is VinDecode.Decoded) SectionTitle(stringResource(R.string.not_asked))
        }
        when (decode) {
            null -> Muted(stringResource(if (car.vin == null) R.string.details_need_vin else R.string.details_looking_up))
            is VinDecode.Failed -> Note(stringResource(lookupFailure(decode.problem)))
            VinDecode.UnknownVin -> Note(stringResource(R.string.details_unknown_vin))
            is VinDecode.Decoded -> {
                decode.warnings.sorted().forEach { Banner(stringResource(warningText(it))) }
                val fromVin = stringResource(R.string.found_from_vin)
                foundDetails(decode.details).forEach { (label, value) -> FoundRow(label, value, fromVin) }
            }
        }
        car.odometers.current?.let { FoundRow(R.string.detail_odometer, odometerText(it, units), whenText(it.at, now)) }
        QuietButton(stringResource(R.string.rename), onRename)
    }
}

@Composable
private fun foundDetails(details: CarDetails): List<Pair<Int, String>> = listOfNotNull(
    details.make?.let { R.string.detail_make to it },
    details.model?.let { R.string.detail_model to it },
    details.year?.let { R.string.detail_year to it.toString() },
    details.engine?.let { R.string.detail_engine to engineText(it) },
    details.fuel?.let { R.string.detail_fuel to stringResource(fuelName(it)) },
)

@Composable
private fun FoundRow(@StringRes label: Int, value: String, source: String) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
        Row(
            Modifier.fillMaxWidth().heightIn(min = OttoSize.foundRow),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
        ) {
            Icon(OttoIcons.Check, contentDescription = null, modifier = Modifier.size(OttoSize.icon), tint = OttoTheme.colors.ink)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
                Text(stringResource(label).uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
                Text(value, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            }
            Muted(source)
        }
    }
}

@Composable
private fun odometerText(reading: OdometerReading, units: Units): String =
    stringResource(R.string.odometer_reading, units.distance.fromMiles(reading.miles), units.distance.symbol)

@Composable
private fun Note(text: String) {
    Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
}

@Composable
private fun engineText(engine: Engine): String = when (engine) {
    Engine.ElectricMotor -> stringResource(R.string.engine_electric_motor)
    is Engine.Combustion -> engine.cylinders?.let { stringResource(R.string.engine_liters_cylinders, engine.liters, it) }
        ?: stringResource(R.string.engine_liters, engine.liters)
}

@StringRes
private fun warningText(warning: DecodeWarning): Int = when (warning) {
    DecodeWarning.CheckDigitWrong -> R.string.details_check_digit
    DecodeWarning.ModelYearWrong -> R.string.details_model_year
}

@StringRes
private fun lookupFailure(problem: LookupProblem): Int = when (problem) {
    LookupProblem.Unreachable -> R.string.details_unreachable
    LookupProblem.BadAnswer -> R.string.details_bad_answer
}

@StringRes
private fun fuelName(fuel: Fuel): Int = when (fuel) {
    Fuel.Gasoline -> R.string.fuel_gasoline
    Fuel.Diesel -> R.string.fuel_diesel
    Fuel.Hybrid -> R.string.fuel_hybrid
    Fuel.PlugInHybrid -> R.string.fuel_plug_in_hybrid
    Fuel.Electric -> R.string.fuel_electric
    Fuel.FlexFuel -> R.string.fuel_flex_fuel
    Fuel.NaturalGas -> R.string.fuel_natural_gas
    Fuel.Propane -> R.string.fuel_propane
    Fuel.Hydrogen -> R.string.fuel_hydrogen
}
