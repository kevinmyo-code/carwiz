package app.otto.voice

import android.os.Build
import app.otto.background.notificationPermissions
import app.otto.ble.BluetoothUse
import app.otto.ble.bluetoothPermissions
import app.otto.ble.permissionsFor

fun callPermissions(sdk: Int = Build.VERSION.SDK_INT): List<String> =
    listOf(MIC_PERMISSION) + nearbyDevices(sdk) + notificationPermissions(sdk)

private fun nearbyDevices(sdk: Int): List<String> =
    if (sdk >= Build.VERSION_CODES.S) bluetoothPermissions(sdk) else permissionsFor(BluetoothUse.Connect, sdk)
