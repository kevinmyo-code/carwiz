package app.otto.voice

import android.Manifest
import android.os.Build
import kotlin.test.Test
import kotlin.test.assertEquals

class CallPermissionsTest {
    @Test
    fun theFirstCallAsksOnlyForTheMic() {
        assertEquals(listOf(Manifest.permission.RECORD_AUDIO), callPermissions(micAllowed = false, Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun aLaterCallAsksForAllOfNearbyDevicesAtOnceSoTheAdapterSearchNeedsNoSecondPrompt() {
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.POST_NOTIFICATIONS),
            callPermissions(micAllowed = true, Build.VERSION_CODES.TIRAMISU),
        )
    }

    @Test
    fun olderAndroidNeedsNoBluetoothPermissionToRouteTheCall() {
        assertEquals(emptyList(), callPermissions(micAllowed = true, Build.VERSION_CODES.R))
    }
}
