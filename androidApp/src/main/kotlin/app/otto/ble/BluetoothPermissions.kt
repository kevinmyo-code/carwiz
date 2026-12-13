package app.otto.ble

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

internal enum class BluetoothUse { Scan, Connect }

@SuppressLint("InlinedApi")
internal fun permissionsFor(use: BluetoothUse, sdk: Int = Build.VERSION.SDK_INT): List<String> = when {
    sdk >= Build.VERSION_CODES.S && use == BluetoothUse.Scan -> listOf(Manifest.permission.BLUETOOTH_SCAN)
    sdk >= Build.VERSION_CODES.S -> listOf(Manifest.permission.BLUETOOTH_CONNECT)
    use == BluetoothUse.Scan -> listOf(Manifest.permission.ACCESS_FINE_LOCATION)
    else -> emptyList()
}

fun bluetoothPermissions(sdk: Int = Build.VERSION.SDK_INT): List<String> = BluetoothUse.entries.flatMap { permissionsFor(it, sdk) }

internal fun Context.grants(permissions: List<String>): Boolean =
    permissions.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
