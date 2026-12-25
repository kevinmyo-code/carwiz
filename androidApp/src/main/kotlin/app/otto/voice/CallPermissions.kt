package app.otto.voice

import android.os.Build
import app.otto.background.notificationPermissions
import app.otto.ble.BluetoothUse
import app.otto.ble.bluetoothPermissions
import app.otto.ble.permissionsFor

fun callPermissions(micAllowed: Boolean, sdk: Int = Build.VERSION.SDK_INT): List<String> =
    if (micAllowed) nearbyDevices(sdk) + notificationPermissions(sdk) else listOf(MIC_PERMISSION)

private fun nearbyDevices(sdk: Int): List<String> =
    if (sdk >= Build.VERSION_CODES.S) bluetoothPermissions(sdk) else permissionsFor(BluetoothUse.Connect, sdk)
