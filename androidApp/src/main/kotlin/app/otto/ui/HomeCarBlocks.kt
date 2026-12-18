package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.Health
import app.otto.garage.SavedCar
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import java.text.NumberFormat
import kotlin.time.Clock

@Composable
fun HomeCarBlocks(car: HomeCar, units: Units, onOpenCar: () -> Unit, onGarage: () -> Unit) {
    when (car) {
        is HomeCar.Own -> OwnCarBlocks(car.car, units, onOpenCar)
        HomeCar.Another -> PlainCarBlock(stringResource(R.string.another_car), stringResource(R.string.another_car_line), onGarage)
        HomeCar.None -> PlainCarBlock(stringResource(R.string.home_no_car), stringResource(R.string.home_no_car_line), onGarage)
    }
}

@Composable
private fun OwnCarBlocks(car: SavedCar, units: Units, onOpen: () -> Unit) {
    val facts = remember(car, units) { car.homeFacts(units, Clock.System.now()) }
    val health = facts.health
    StatusBlock(
        tone = if (health is Health.Trouble) StatusTone.Alert else StatusTone.Plain,
        word = healthWord(health),
        onClick = onOpen,
        icon = healthIcon(health),
        line = scanLine(health),
        stats = facts.stats.map { statOf(it) },
        clickLabel = stringResource(R.string.open_car, car.name),
    )
    MissingDetailsMarker(facts.gaps, onOpen = onOpen)
    facts.topCode?.let { code ->
        Tile(stringResource(R.string.home_top_code), code.value, OttoTheme.type.code, onOpen, line = codeMeaning(code))
    }
}

@Composable
private fun statOf(stat: HomeStat): Stat = when (stat) {
    is HomeStat.Codes -> Stat(stringResource(R.string.home_stat_codes), stat.count.toString())
    is HomeStat.Monitors -> Stat(
        stringResource(R.string.home_stat_monitors),
        stringResource(R.string.home_stat_monitors_value, stat.ready.complete, stat.ready.supported),
    )
    is HomeStat.Odometer -> Stat(stringResource(R.string.home_stat_odometer, stat.unit.symbol), NumberFormat.getIntegerInstance().format(stat.reading))
}

@Composable
private fun PlainCarBlock(title: String, line: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(OttoTheme.colors.card, OttoTheme.shapes.card)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = OttoSize.statusSides, vertical = OttoSpace.block),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.tight),
    ) {
        Text(title, style = OttoTheme.type.subtitle, color = OttoTheme.colors.ink)
        Text(line, style = OttoTheme.type.body, color = OttoTheme.colors.muted)
    }
}
