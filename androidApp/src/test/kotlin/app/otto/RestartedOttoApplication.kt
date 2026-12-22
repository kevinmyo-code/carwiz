package app.otto

import android.Manifest
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ComponentName
import android.content.Intent
import java.io.File
import org.robolectric.Shadows.shadowOf

open class RestartedOttoApplication : TestOttoApplication() {
    override fun onCreate() {
        shadowOf(this).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.POST_NOTIFICATIONS)
        File(filesDir, "held-adapter.json").writeText("""{"address":"$SAVED_DONGLE","name":"OBDII"}""")
        shadowOf(getSystemService(ActivityManager::class.java)).addApplicationExitInfo(packageName, KILLED_PROCESS, ApplicationExitInfo.REASON_LOW_MEMORY, 0)
        super.onCreate()
    }

    override fun startService(service: Intent): ComponentName? = throw IllegalStateException("Not allowed to start service $service: app is in background")

    companion object {
        const val SAVED_DONGLE = "AA:BB:CC:DD:EE:FF"
        private const val KILLED_PROCESS = 4_211
    }
}
