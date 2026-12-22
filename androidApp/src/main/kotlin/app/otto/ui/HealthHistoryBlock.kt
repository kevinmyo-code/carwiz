package app.otto.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.otto.R
import app.otto.garage.HealthTimeline
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun HealthHistoryBlock(timeline: HealthTimeline, make: String?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Block(modifier.clip(OttoTheme.shapes.card).clickable(role = Role.Button, onClick = onOpen), spacing = OttoSpace.row) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.health_history), Modifier.weight(1f), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
        }
        Text(headlineText(timeline.headline, timeline.window), style = OttoTheme.type.subtitle, color = OttoTheme.colors.ink)
        timeline.carLanes.forEach { CodeLaneRow(it, codeMeaning(it.code, make), showMeaning = false, timeline.window) }
        if (timeline.carLanes.isNotEmpty()) TickRow(timeline.ticks)
        if (timeline.lanesLeftOut > 0) Muted(stringResource(R.string.health_more, timeline.lanesLeftOut))
    }
}
