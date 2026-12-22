package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.model.Build
import app.otto.model.BuildFacts
import app.otto.model.Cab
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.Gearbox
import app.otto.model.Plant
import app.otto.model.Transmission
import app.otto.theme.OttoTheme

@Composable
fun BuildSection(facts: BuildFacts, modifier: Modifier = Modifier) {
    val build = facts.build
    ListBlock(modifier, head = stringResource(R.string.build_card)) {
        build.plant?.let { FactRow(stringResource(R.string.build_plant), it.place) }
        facts.engine?.let { FactRow(stringResource(R.string.detail_engine), builtEngine(it, facts.engineKind)) }
        build.horsepower?.let { FactRow(stringResource(R.string.build_power), stringResource(R.string.build_power_when_new, it)) }
        build.drive?.let { FactRow(stringResource(R.string.build_drive), stringResource(driveName(it))) }
        build.cab?.let { FactRow(stringResource(R.string.build_cab), stringResource(cabName(it))) }
        FactRow(stringResource(R.string.build_gearbox), build.transmission?.let { gearboxText(it) } ?: stringResource(R.string.build_not_in_vin))
    }
}

@Composable
internal fun builtEngine(engine: Engine, kind: String?): String = when (engine) {
    Engine.ElectricMotor -> stringResource(R.string.engine_electric_motor)
    is Engine.Combustion -> kind?.let { stringResource(R.string.engine_liters_kind, engine.liters, it) } ?: stringResource(R.string.engine_liters, engine.liters)
}

@Composable
internal fun gearboxText(transmission: Transmission): String {
    val name = stringResource(gearboxName(transmission.gearbox))
    return transmission.speeds?.let { stringResource(R.string.gearbox_speeds, name, it) } ?: name
}

@StringRes
internal fun driveName(drive: Drive): Int = when (drive) {
    Drive.FrontWheel -> R.string.drive_front_wheel
    Drive.RearWheel -> R.string.drive_rear_wheel
    Drive.AllWheel -> R.string.drive_all_wheel
    Drive.FourWheel -> R.string.drive_four_wheel
}

@StringRes
private fun cabName(cab: Cab): Int = when (cab) {
    Cab.Regular -> R.string.cab_regular
    Cab.Extended -> R.string.cab_extended
    Cab.Crew -> R.string.cab_crew
    Cab.Mega -> R.string.cab_mega
}

@StringRes
private fun gearboxName(gearbox: Gearbox): Int = when (gearbox) {
    Gearbox.Automatic -> R.string.gearbox_automatic
    Gearbox.Manual -> R.string.gearbox_manual
    Gearbox.Cvt -> R.string.gearbox_cvt
    Gearbox.DualClutch -> R.string.gearbox_dual_clutch
    Gearbox.AutomatedManual -> R.string.gearbox_automated_manual
}

@PreviewLightDark
@Composable
private fun BuildPreview() {
    val dearborn = Plant("Dearborn", "Michigan", "United States")
    OttoTheme { BuildSection(BuildFacts("F-150", Engine.Combustion(3.5, 6), Build(plant = dearborn, horsepower = 365, cab = Cab.Crew, engineForm = EngineForm.V))) }
}
