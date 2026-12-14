package app.otto.voice

import android.Manifest
import android.os.Build
import kotlin.test.Test
import kotlin.test.assertEquals

class CallPermissionsTest {
    @Test
    fun android12AndLaterAskForAllOfNearbyDevicesAtCallStartSoTheAdapterSearchNeedsNoSecondPrompt() {
        assertEquals(
            listOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.POST_NOTIFICATIONS,
            ),
            callPermissions(Build.VERSION_CODES.TIRAMISU),
        )
    }

    @Test
    fun olderAndroidNeedsNoBluetoothPermissionToRouteTheCall() {
        assertEquals(listOf(Manifest.permission.RECORD_AUDIO), callPermissions(Build.VERSION_CODES.R))
    }
}
