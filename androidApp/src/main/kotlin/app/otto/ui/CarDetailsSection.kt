package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.LookupProblem
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.OdometerReading
import app.otto.model.criticalGaps
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun CarDetailsSection(car: SavedCar, now: Instant = Clock.System.now()) {
    val decode = car.decode
    val details = (decode as? VinDecode.Decoded)?.details
    Section {
        SectionTitle(stringResource(R.string.car_details))
        when (decode) {
            null -> Muted(stringResource(if (car.vin == null) R.string.details_need_vin else R.string.details_looking_up))
            is VinDecode.Failed -> Warning(stringResource(lookupFailure(decode.problem)))
            VinDecode.UnknownVin -> Warning(stringResource(R.string.details_unknown_vin))
            is VinDecode.Decoded -> {
                DetailRows(decode.details)
                if (decode.checkDigitWrong) Warning(stringResource(R.string.details_check_digit))
            }
        }
        DetailRow(R.string.detail_odometer, car.odometer?.let { odometerText(it, now) })
        val gaps = criticalGaps(details, car.odometer, now, milesNow = null)
        if (gaps.isEmpty()) {
            Muted(stringResource(R.string.details_complete))
        } else {
            Text(stringResource(R.string.details_needed, gaps.map { stringResource(gapWord(it)) }.joinToString()), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
        }
    }
}

@Composable
private fun DetailRows(details: CarDetails) {
    DetailRow(R.string.detail_make, details.make)
    DetailRow(R.string.detail_model, details.model)
    DetailRow(R.string.detail_year, details.year?.toString())
    DetailRow(R.string.detail_engine, details.engine?.let { engineText(it) })
    DetailRow(R.string.detail_fuel, details.fuel?.let { stringResource(fuelName(it)) })
}

@Composable
private fun DetailRow(@StringRes label: Int, value: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        Text(value ?: stringResource(R.string.detail_unknown), style = OttoTheme.type.small, color = if (value == null) OttoTheme.colors.onWarning else OttoTheme.colors.ink)
    }
}

@Composable
private fun Warning(text: String) {
    Text(text, style = OttoTheme.type.small, color = OttoTheme.colors.onWarning)
}

@Composable
private fun engineText(engine: Engine): String = when (engine) {
    Engine.ElectricMotor -> stringResource(R.string.engine_electric_motor)
    is Engine.Combustion -> engine.cylinders?.let { stringResource(R.string.engine_liters_cylinders, engine.liters, it) }
        ?: stringResource(R.string.engine_liters, engine.liters)
}

@Composable
private fun odometerText(reading: OdometerReading, now: Instant): String =
    stringResource(R.string.odometer_reading, reading.miles.value, whenText(reading.at, now))

@StringRes
private fun lookupFailure(problem: LookupProblem): Int = when (problem) {
    LookupProblem.Unreachable -> R.string.details_unreachable
    LookupProblem.BadAnswer -> R.string.details_bad_answer
}

@StringRes
private fun gapWord(gap: CriticalGap): Int = when (gap) {
    is CriticalGap.StaleOdometer -> R.string.gap_stale_odometer
    is CriticalGap.Missing -> when (gap.detail) {
        CriticalDetail.Make -> R.string.gap_make
        CriticalDetail.Model -> R.string.gap_model
        CriticalDetail.Year -> R.string.gap_year
        CriticalDetail.Engine -> R.string.gap_engine
        CriticalDetail.Fuel -> R.string.gap_fuel
        CriticalDetail.Odometer -> R.string.gap_odometer
    }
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
