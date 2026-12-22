package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.activeAdapter
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun LinkStatus(
    link: LinkState,
    held: NearbyAdapter?,
    onDisconnect: () -> Unit,
    notificationsOff: Boolean,
    onOpenAppSettings: () -> Unit,
    onOpenAdapter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (link == LinkState.Idle) return
    Block(modifier, head = stringResource(R.string.adapter)) {
        HeldLink(link, held, stringResource(R.string.disconnect), onDisconnect)
        if (link.activeAdapter != null && notificationsOff) NotificationsOffNotice(onOpenAppSettings)
        Rule()
        ListRow(onOpenAdapter) {
            Text(stringResource(R.string.adapter_change), Modifier.weight(1f), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
        }
    }
}

@Composable
fun HeldLink(link: LinkState, held: NearbyAdapter?, release: String, onRelease: () -> Unit) {
    val line = linkLine(link) ?: return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
        itemVerticalAlignment = Alignment.CenterVertically,
        maxItemsInEachRow = tilesInARow(),
    ) {
        Box(Modifier.weight(1f)) {
            if (link is LinkState.Lost) {
                Banner(line, line = stringResource(problemText(link.problem).what))
            } else {
                LinkLine(line)
            }
        }
        if (held != null) SecondButton(release, onRelease)
    }
}

@Composable
fun LinkLine(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Lamp(OttoTheme.colors.ink)
        Text(text, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
    }
}

@Composable
fun linkLine(link: LinkState): String? = when (link) {
    LinkState.Idle -> null
    is LinkState.Connecting -> stringResource(R.string.link_connecting, link.adapter.label)
    is LinkState.Connected -> stringResource(R.string.link_connected, link.adapter.label)
    is LinkState.Reconnecting -> stringResource(R.string.link_reconnecting, link.adapter.label)
    is LinkState.Paused -> stringResource(R.string.link_paused, link.adapter.label)
    is LinkState.Asleep -> stringResource(R.string.link_asleep, link.adapter.label)
    is LinkState.Lost -> stringResource(R.string.link_lost, link.adapter.label)
}
