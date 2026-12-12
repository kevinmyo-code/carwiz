package app.otto.ble

import android.Manifest
import android.os.Build
import kotlin.test.Test
import kotlin.test.assertEquals

class BluetoothPermissionsTest {
    @Test
    fun android12AndLaterAskForNearbyDevices() {
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT),
            bluetoothPermissions(Build.VERSION_CODES.S),
        )
    }

    @Test
    fun olderAndroidAsksForLocationToScan() {
        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), bluetoothPermissions(Build.VERSION_CODES.R))
        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), bluetoothPermissions(Build.VERSION_CODES.O))
    }
}
