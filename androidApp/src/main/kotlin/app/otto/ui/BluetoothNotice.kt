package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R

@Composable
fun BluetoothNotice(onOpenAppSettings: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Muted(stringResource(R.string.problem_not_allowed))
        Muted(stringResource(R.string.call_bluetooth_in_settings))
        SecondButton(stringResource(R.string.app_settings), onOpenAppSettings)
    }
}
