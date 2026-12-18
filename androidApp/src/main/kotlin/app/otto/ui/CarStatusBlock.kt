package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.Health
import java.text.NumberFormat

@Composable
fun CarStatusBlock(facts: CarFacts, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, clickLabel: String? = null) {
    val health = facts.health
    StatusBlock(
        tone = if (health is Health.Trouble) StatusTone.Alert else StatusTone.Plain,
        word = healthWord(health),
        modifier = modifier,
        onClick = onClick,
        icon = healthIcon(health),
        line = scanLine(health),
        stats = facts.stats.map { statOf(it) },
        clickLabel = clickLabel,
    )
}

@Composable
private fun healthIcon(health: Health): ImageVector? = when (health) {
    is Health.Trouble -> OttoIcons.Engine
    is Health.Clear -> OttoIcons.Check
    Health.NotScanned, is Health.Incomplete -> null
}

@Composable
private fun statOf(stat: CarStat): Stat = when (stat) {
    is CarStat.Codes -> Stat(stringResource(R.string.home_stat_codes), stat.count.toString())
    is CarStat.Monitors -> Stat(
        stringResource(R.string.home_stat_monitors),
        stringResource(R.string.home_stat_monitors_value, stat.ready.complete, stat.ready.supported),
    )
    is CarStat.Odometer -> Stat(stringResource(R.string.home_stat_odometer, stat.unit.symbol), NumberFormat.getIntegerInstance().format(stat.reading))
}
