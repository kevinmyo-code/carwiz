package app.otto.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.heldAdapter
import app.otto.theme.OttoTheme

@Composable
fun LinkStatus(
    link: LinkState,
    onDisconnect: () -> Unit,
    notificationsOff: Boolean,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val line = when (link) {
        LinkState.Idle -> return
        is LinkState.Connecting -> stringResource(R.string.link_connecting, link.adapter.label())
        is LinkState.Connected -> stringResource(R.string.link_connected, link.adapter.label())
        is LinkState.Reconnecting -> stringResource(R.string.link_reconnecting, link.adapter.label(), link.attempt)
        is LinkState.Paused -> stringResource(R.string.link_paused, link.adapter.label())
        is LinkState.Lost -> stringResource(R.string.link_lost, link.adapter.label())
    }
    Section(modifier) {
        Text(line, style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
        if (link is LinkState.Lost) Muted(stringResource(problemText(link.problem).what))
        if (link.heldAdapter != null) {
            if (notificationsOff) NotificationsOffNotice(onOpenAppSettings)
            SecondButton(stringResource(R.string.disconnect), onDisconnect)
        }
    }
}

private fun NearbyAdapter.label(): String = name ?: address
