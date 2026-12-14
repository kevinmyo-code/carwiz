package app.otto.ble

import android.app.Activity

enum class BluetoothAccess {
    Allowed,
    AskAgain,
    InSettings,
}

fun Activity.bluetoothAccess(): BluetoothAccess = when {
    grants(bluetoothPermissions()) -> BluetoothAccess.Allowed
    bluetoothPermissions().any(::shouldShowRequestPermissionRationale) -> BluetoothAccess.AskAgain
    else -> BluetoothAccess.InSettings
}
