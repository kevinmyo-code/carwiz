package app.otto.background

import android.Manifest
import android.os.Build
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationPermissionTest {
    @Test
    fun android13AndLaterAskToPostNotifications() {
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), notificationPermissions(Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun olderAndroidNeedsNoAsk() {
        assertEquals(emptyList(), notificationPermissions(Build.VERSION_CODES.S_V2))
        assertEquals(emptyList(), notificationPermissions(Build.VERSION_CODES.O))
    }
}
