package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
    modifier: Modifier = Modifier,
) {
    val line = linkLine(link) ?: return
    Block(modifier, head = stringResource(R.string.adapter)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.row)) {
            Box(Modifier.weight(1f)) {
                if (link is LinkState.Lost) {
                    Banner(line, line = stringResource(problemText(link.problem).what))
                } else {
                    LinkLine(line)
                }
            }
            if (held != null) SecondButton(stringResource(R.string.disconnect), onDisconnect)
        }
        if (link.activeAdapter != null && notificationsOff) NotificationsOffNotice(onOpenAppSettings)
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
