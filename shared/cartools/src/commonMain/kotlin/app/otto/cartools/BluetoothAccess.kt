package app.otto.cartools

import app.otto.garage.RadioPermission

enum class BluetoothAccess {
    Allowed,
    AskAgain,
    InSettings,
}

fun bluetoothAccess(permission: RadioPermission): BluetoothAccess = when (permission) {
    RadioPermission.Allowed -> BluetoothAccess.Allowed
    RadioPermission.NotAsked -> BluetoothAccess.AskAgain
    RadioPermission.Refused -> BluetoothAccess.InSettings
}
