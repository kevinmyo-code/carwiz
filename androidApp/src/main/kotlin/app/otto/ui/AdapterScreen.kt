package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.SavedCar
import app.otto.garage.ScanState
import app.otto.garage.activeAdapter
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun AdapterScreen(
    link: LinkState,
    held: NearbyAdapter?,
    scan: ScanState,
    actions: ScanActions,
    onForget: () -> Unit,
    onShareLog: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    car: SavedCar? = null,
    notificationsOff: Boolean = false,
) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = OttoSpace.section)) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.adapter_title))
        Column(Modifier.padding(horizontal = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
            Block(head = stringResource(R.string.adapter_this_phone)) {
                if (link == LinkState.Idle) Muted(stringResource(R.string.adapter_none))
                else HeldLink(link, held, stringResource(R.string.forget), onForget)
                if (link.activeAdapter != null && notificationsOff) NotificationsOffNotice(actions.onOpenAppSettings)
            }
            Block(head = stringResource(R.string.adapter_find_title)) {
                when (scan) {
                    is ScanState.Searching -> ScanSearching(scan.adapters, actions, pickWord = stringResource(R.string.adapter_use), inUse = held)
                    is ScanState.Seen -> ScanSeen(scan.adapters, actions, pickWord = stringResource(R.string.adapter_use), inUse = held)
                    is ScanState.ReadingCar -> ScanReading(scan.adapter)
                    is ScanState.Failed -> ScanFailed(scan.problem, actions)
                    ScanState.Idle, is ScanState.Found, is ScanState.NewCar -> MainButton(stringResource(R.string.adapter_find), actions.onStart)
                }
            }
            PortBlock(car)
            AdapterPicksBlock()
            QuietButton(stringResource(R.string.share_debug_log), onShareLog)
        }
    }
}

@PreviewLightDark
@Composable
private fun AdapterPreview() {
    OttoTheme {
        val obdLink = NearbyAdapter("00:11", "OBDLink CX")
        AdapterScreen(
            link = LinkState.Connected(obdLink),
            held = obdLink,
            scan = ScanState.Searching(listOf(obdLink, NearbyAdapter("22:33", "V-LINK")), target = null),
            actions = ScanActions({}, {}, {}, {}, {}),
            onForget = {},
            onShareLog = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
