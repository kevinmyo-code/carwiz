package app.otto.voice

import android.os.Build
import app.otto.background.notificationPermissions
import app.otto.ble.BluetoothUse
import app.otto.ble.permissionsFor

fun callPermissions(sdk: Int = Build.VERSION.SDK_INT): List<String> =
    listOf(MIC_PERMISSION) + permissionsFor(BluetoothUse.Connect, sdk) + notificationPermissions(sdk)
