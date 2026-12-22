package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.LeakSketch

@Composable
fun LeakHuntCard(card: CallCard.LeakHunt, modifier: Modifier = Modifier) {
    val map = card.map
    Block(modifier, head = stringResource(R.string.card_leak_label), note = stringResource(R.string.card_from_repair_sites)) {
        Text(map.title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        SketchCanvas(remember(map) { LeakSketch.of(map) })
        Text(map.caption, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        Column {
            Ruled(map.spots.withIndex().toList()) { (index, spot) -> NumberedRow(index + 1, spot.name, spot.check) }
        }
        Text(stringResource(R.string.card_leak_sources, map.sites.joinToString()), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
    }
}
