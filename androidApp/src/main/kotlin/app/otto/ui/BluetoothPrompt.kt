package app.otto.ui

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.otto.ble.bluetoothAccess
import app.otto.ble.bluetoothPermissions
import app.otto.cartools.BluetoothAccess
import app.otto.cartools.BluetoothAsk

@Composable
fun CallBluetoothPrompt(calls: CallViewModel, screen: CallScreenState?) {
    BluetoothPrompt(screen?.takeUnless { it.call.over }?.bluetooth, calls::bluetoothPrompted, calls::bluetoothAnswered, calls::bluetoothUnanswered)
}

@Composable
private fun BluetoothPrompt(ask: BluetoothAsk?, onPrompted: () -> Unit, onAnswered: (BluetoothAccess) -> Unit, onUnanswered: () -> Unit) {
    val activity = checkNotNull(LocalActivity.current) { "the Bluetooth prompt needs an activity" }
    val prompt = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        if (answers.isEmpty()) onUnanswered() else onAnswered(activity.bluetoothAccess())
    }
    LaunchedEffect(ask) {
        if (ask == BluetoothAsk.Prompt) {
            onPrompted()
            prompt.launch(bluetoothPermissions().toTypedArray())
        }
    }
    LifecycleResumeEffect(activity, ask) {
        if (ask == BluetoothAsk.InSettings && activity.bluetoothAccess() == BluetoothAccess.Allowed) onAnswered(BluetoothAccess.Allowed)
        onPauseOrDispose {}
    }
}
