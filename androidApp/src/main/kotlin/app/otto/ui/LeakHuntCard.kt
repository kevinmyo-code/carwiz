package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.model.LeakSpot
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.LeakSketch

private val numberDisc = 22.dp

@Composable
fun LeakHuntCard(card: CallCard.LeakHunt, modifier: Modifier = Modifier) {
    val map = card.map
    Block(modifier, head = stringResource(R.string.card_leak_label), note = stringResource(R.string.card_from_repair_sites)) {
        Text(map.engine, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        SketchCanvas(remember(map) { LeakSketch.of(map) })
        Text(stringResource(R.string.card_leak_top_view), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        Column {
            Ruled(map.spots.withIndex().toList()) { (index, spot) -> SpotRow(index + 1, spot) }
        }
        Text(stringResource(R.string.card_leak_sources, map.sites.joinToString()), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
    }
}

@Composable
private fun SpotRow(number: Int, spot: LeakSpot) {
    Row(Modifier.padding(vertical = OttoSpace.near), horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), verticalAlignment = Alignment.Top) {
        NumberDisc(number)
        Column(Modifier.weight(1f)) {
            Text(spot.name, style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            Text(spot.check, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        }
    }
}

@Composable
private fun NumberDisc(number: Int) {
    Box(Modifier.size(numberDisc).background(OttoTheme.colors.ink, CircleShape), contentAlignment = Alignment.Center) {
        Text(number.toString(), style = OttoTheme.type.code.copy(fontSize = 13.sp, lineHeight = 16.sp), color = OttoTheme.colors.card)
    }
}
