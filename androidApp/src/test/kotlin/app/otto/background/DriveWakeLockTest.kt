package app.otto.background

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import java.time.Duration
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowPowerManager
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(application = FakeBackgroundApp::class)
class DriveWakeLockTest {
    private val app = RuntimeEnvironment.getApplication() as FakeBackgroundApp
    private val awake get() = ShadowPowerManager.getLatestWakeLock()?.isHeld == true

    private fun aServiceWatchingTheCar(): ServiceController<OttoService> {
        app.work.value = BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true))
        return Robolectric.buildService(OttoService::class.java, Intent(app, OttoService::class.java)).create().startCommand(0, 1).also { ShadowLooper.idleMainLooper() }
    }

    private fun theDriveIsChecked() {
        app.driveCheckedAt.value = TimeSource.Monotonic.markNow()
        ShadowLooper.idleMainLooper()
    }

    private fun theCarIsParked() {
        app.driveCheckedAt.value = null
        ShadowLooper.idleMainLooper()
    }

    @AfterTest
    fun forgetTheLocks() = ShadowPowerManager.clearWakeLocks()

    @Test
    fun aDriveKeepsThePhoneAwakeUntilTheCarIsParked() {
        aServiceWatchingTheCar()
        assertFalse(awake)
        repeat(3) {
            theDriveIsChecked()
            assertTrue(awake)
            ShadowSystemClock.advanceBy(Duration.ofMinutes(4))
            assertTrue(awake)
        }
        theCarIsParked()
        assertFalse(awake)
        assertEquals(listOf("Otto/Live the phone stays awake for the drive", "Otto/Live the phone may sleep again"), app.lines.filter { "Otto/Live" in it })
    }

    @Test
    fun aReadThatHangsLetsThePhoneSleep() {
        aServiceWatchingTheCar()
        theDriveIsChecked()
        ShadowSystemClock.advanceBy(Duration.ofMinutes(6))
        assertFalse(awake)
        theDriveIsChecked()
        assertTrue(awake)
    }

    @Test
    fun aServiceThatStopsLetsThePhoneSleep() {
        val service = aServiceWatchingTheCar()
        theDriveIsChecked()
        assertTrue(awake)
        service.destroy()
        ShadowLooper.idleMainLooper()
        assertFalse(awake)
    }

    @Test
    fun theAppAsksAndroidForTheRightToStayAwake() {
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertContains(asked.toList(), Manifest.permission.WAKE_LOCK)
    }
}
