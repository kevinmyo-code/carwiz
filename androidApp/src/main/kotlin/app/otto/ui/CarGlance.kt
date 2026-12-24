package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.garage.Health
import app.otto.garage.MaintenanceSummary
import app.otto.garage.SavedCar
import app.otto.garage.alertTemperature
import app.otto.garage.health
import app.otto.garage.serviceDue
import app.otto.garage.summary
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock

private const val TILE_LINE_ROWS = 2
private val SMALLEST_TILE_NAME = 12.sp

private class TileLine(val text: String, val alarm: Boolean = false)

private class CarTile(@StringRes val name: Int, val line: TileLine, val opens: Route)

@Composable
fun CarHealth(car: SavedCar, units: Units, modifier: Modifier = Modifier) {
    val health = remember(car) { car.health() }
    StatusBlock(
        tone = healthTone(health),
        word = healthWord(health),
        icon = healthIcon(health),
        iconPlace = IconPlace.Beside,
        iconDraws = health is Health.Clear,
        line = statusLine(car, units),
        modifier = modifier,
    )
}

@Composable
fun HotEngineBlock(celsius: Double, units: Units, modifier: Modifier = Modifier) = StatusBlock(
    tone = StatusTone.Alert,
    word = stringResource(R.string.drive_alert_hot),
    line = stringResource(R.string.drive_alert_hot_text, alertTemperature(celsius, units)),
    modifier = modifier,
)

@Composable
fun CarTiles(car: SavedCar, onGo: (Route) -> Unit, modifier: Modifier = Modifier) {
    val maintenance = remember(car) { car.serviceDue(Clock.System.now()).summary() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
        carTiles(car, maintenance).chunked(tilesInARow()).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
                row.forEach { tile -> CarTileFace(tile, onClick = { onGo(tile.opens) }, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun carTiles(car: SavedCar, maintenance: MaintenanceSummary): List<CarTile> = listOf(
    CarTile(R.string.codes, codesLine(car), Route.Codes(car.id)),
    CarTile(R.string.maintenance, maintenanceLine(maintenance), Route.Maintenance(car.id)),
    CarTile(R.string.live_data, TileLine(stringResource(R.string.home_live_data_line)), Route.LiveData(car.id)),
    CarTile(R.string.drive_history, TileLine(stringResource(R.string.home_drive_history_line)), Route.DriveHistory(car.id)),
)

@Composable
private fun codesLine(car: SavedCar): TileLine {
    val reads = car.scans.lastOrNull()?.reads ?: return TileLine(stringResource(R.string.health_not_scanned))
    return when (val count = reads.codeCount()) {
        null -> TileLine(stringResource(R.string.home_codes_not_read))
        0 -> TileLine(stringResource(R.string.home_no_codes))
        else -> TileLine(pluralStringResource(R.plurals.health_codes, count, count), alarm = true)
    }
}

@Composable
private fun maintenanceLine(summary: MaintenanceSummary): TileLine = when (summary) {
    MaintenanceSummary.NoRecords -> TileLine(stringResource(R.string.maintenance_no_records))
    is MaintenanceSummary.Logged -> TileLine(summaryWord(summary), alarm = summary.needsWork())
}

@Composable
private fun statusLine(car: SavedCar, units: Units): String? {
    val health = car.health()
    if (health is Health.StillChecking) {
        return stringResource(R.string.home_still_checking, whenText(health.at), health.monitors.complete, health.monitors.supported)
    }
    val scanned = car.scans.lastOrNull()?.let { whenText(it.at) }
    val odometer = car.odometers.current?.let { readingText(it, units) }
    return when {
        scanned != null && odometer != null -> stringResource(R.string.home_scanned_odometer, scanned, odometer)
        scanned != null -> stringResource(R.string.codes_scanned, scanned)
        else -> odometer
    }
}

@Composable
private fun CarTileFace(tile: CarTile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TileFace(onClick, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FittedLine(stringResource(tile.name), OttoTheme.type.heading.copy(color = OttoTheme.colors.ink), SMALLEST_TILE_NAME, Modifier.weight(1f))
            Icon(OttoIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(OttoSize.chevron), tint = OttoTheme.colors.ink)
        }
        Spacer(Modifier.heightIn(min = OttoSpace.section).weight(1f))
        Text(
            tile.line.text,
            style = OttoTheme.type.small,
            color = if (tile.line.alarm) OttoTheme.colors.fault else OttoTheme.colors.muted,
            maxLines = TILE_LINE_ROWS,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun healthTone(health: Health): StatusTone = if (health is Health.Trouble) StatusTone.Alert else StatusTone.Plain

@Composable
fun healthIcon(health: Health): ImageVector? = when (health) {
    is Health.Trouble -> OttoIcons.Engine
    is Health.Clear -> OttoIcons.Check
    Health.NotScanned, is Health.Incomplete, is Health.NoMonitors, is Health.StillChecking -> null
}
