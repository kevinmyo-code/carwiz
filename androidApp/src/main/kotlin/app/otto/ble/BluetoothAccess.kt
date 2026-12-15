package app.otto.ble

import android.app.Activity
import app.otto.cartools.BluetoothAccess

fun Activity.bluetoothAccess(): BluetoothAccess = when {
    grants(bluetoothPermissions()) -> BluetoothAccess.Allowed
    bluetoothPermissions().any(::shouldShowRequestPermissionRationale) -> BluetoothAccess.AskAgain
    else -> BluetoothAccess.InSettings
}
