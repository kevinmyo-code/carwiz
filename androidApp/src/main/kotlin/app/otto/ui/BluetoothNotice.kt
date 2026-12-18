package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R

@Composable
fun BluetoothNotice(onOpenAppSettings: () -> Unit, modifier: Modifier = Modifier) {
    Banner(stringResource(R.string.problem_not_allowed), modifier, line = stringResource(R.string.call_bluetooth_in_settings)) {
        SecondButton(stringResource(R.string.app_settings), onOpenAppSettings)
    }
}
