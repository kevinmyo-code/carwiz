package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.garage.LookupProblem
import app.otto.garage.SavedCar
import app.otto.garage.VinDecode
import app.otto.garage.VinSource
import app.otto.garage.vinSource
import app.otto.garage.wantsVin
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DecodeWarning
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.model.known
import app.otto.storage.CarPhoto
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlin.time.Instant

private const val LOOKUP_DIMMEST = 0.5f

@Composable
fun CarDetailsSection(
    car: SavedCar,
    photo: CarPhoto?,
    photoActions: CarPhotoActions,
    units: Units,
    onRename: () -> Unit,
    onTypeVin: () -> Unit,
    onEditDetails: () -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Clock.System.now(),
) {
    val decode = car.decode
    val note = if (decode is VinDecode.Decoded) stringResource(R.string.not_asked) else null
    Block(modifier, head = stringResource(R.string.car_details), note = note) {
        CarPhotoPart(photo, photoActions)
        when (decode) {
            null -> LookupLine(car)
            is VinDecode.Failed -> Note(stringResource(lookupFailure(decode.problem)))
            VinDecode.UnknownVin -> Note(stringResource(R.string.details_unknown_vin))
            is VinDecode.Decoded -> decode.warnings.sorted().forEach { Banner(stringResource(warningText(it))) }
        }
        car.vin?.let { FoundRow(R.string.detail_vin, it.value, stringResource(if (car.vinSource == VinSource.Car) R.string.vin_from_car else R.string.vin_from_user), valueStyle = OttoTheme.type.code.copy(fontSize = 15.sp, lineHeight = 22.sp)) }
        val told = car.told.known()
        val known = knownDetails(car.details)
        val found = newcomers(car.id, known.map { it.detail })
        known.forEach {
            key(it.detail) {
                FoundRow(it.label, it.value, stringResource(if (it.detail in told) R.string.found_from_user else R.string.found_from_vin), Modifier.arrivesInTurn(found.indexOf(it.detail)))
            }
        }
        car.odometers.current?.let { FoundRow(R.string.detail_odometer, readingText(it, units), whenText(it.at, now)) }
        car.receivedAt?.let { Muted(stringResource(R.string.car_from_earlier_owner, dayText(it))) }
        FlowRow(Modifier.wordsAtStart()) {
            QuietButton(stringResource(R.string.edit_details), onEditDetails)
            QuietButton(stringResource(R.string.rename), onRename)
            if (car.vinSource != VinSource.Car) QuietButton(stringResource(if (car.vin == null) R.string.vin_type else R.string.vin_change), onTypeVin)
        }
    }
}

private class KnownDetail(val detail: CriticalDetail, @StringRes val label: Int, val value: String)

@Composable
private fun knownDetails(details: CarDetails): List<KnownDetail> = listOfNotNull(
    details.make?.let { KnownDetail(CriticalDetail.Make, R.string.detail_make, it) },
    details.model?.let { KnownDetail(CriticalDetail.Model, R.string.detail_model, it) },
    details.year?.let { KnownDetail(CriticalDetail.Year, R.string.detail_year, it.toString()) },
    details.engine?.let { KnownDetail(CriticalDetail.Engine, R.string.detail_engine, engineText(it)) },
    details.fuel?.let { KnownDetail(CriticalDetail.Fuel, R.string.detail_fuel, stringResource(fuelName(it))) },
)

@Composable
private fun LookupLine(car: SavedCar) {
    if (car.vin != null) {
        val breath = rememberBreath(LOOKUP_DIMMEST)
        Muted(stringResource(R.string.details_looking_up), Modifier.graphicsLayer { alpha = breath() })
    } else if (car.wantsVin) {
        Muted(stringResource(R.string.details_need_vin))
    }
}

@Composable
private fun FoundRow(@StringRes label: Int, value: String, source: String, modifier: Modifier = Modifier, valueStyle: TextStyle = OttoTheme.type.heading) {
    Column(modifier.fillMaxWidth()) {
        Rule()
        BlockRow(tallest = OttoSize.foundRow) {
            Icon(OttoIcons.Check, contentDescription = null, modifier = Modifier.size(OttoSize.icon), tint = OttoTheme.colors.ink)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
                Text(stringResource(label), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
                Text(value, style = valueStyle, color = OttoTheme.colors.ink)
            }
            Muted(source)
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
}

@Composable
fun engineText(engine: Engine): String = when (engine) {
    Engine.ElectricMotor -> stringResource(R.string.engine_electric_motor)
    is Engine.Combustion -> engine.cylinders?.let { stringResource(R.string.engine_liters_cylinders, engine.liters, it) }
        ?: stringResource(R.string.engine_liters, engine.liters)
}

@StringRes
internal fun warningText(warning: DecodeWarning): Int = when (warning) {
    DecodeWarning.CheckDigitWrong -> R.string.details_check_digit
    DecodeWarning.ModelYearWrong -> R.string.details_model_year
}

@StringRes
private fun lookupFailure(problem: LookupProblem): Int = when (problem) {
    LookupProblem.Unreachable -> R.string.details_unreachable
    LookupProblem.BadAnswer -> R.string.details_bad_answer
}

@StringRes
fun fuelName(fuel: Fuel): Int = when (fuel) {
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
