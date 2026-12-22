package app.otto.background

import android.app.ApplicationExitInfo
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import app.otto.OttoApplication
import app.otto.RestartedOttoApplication
import app.otto.garage.activeAdapter
import app.otto.runMainUntil
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = RestartedOttoApplication::class)
class ServiceRestartTest {
    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val link get() = app.graph.carWatch

    @AfterTest
    fun letTheDongleGo() {
        link.disconnect()
        runMainUntil("the link letting the dongle go") { link.state.value.activeAdapter == null }
    }

    @Test
    fun theServiceAndroidRestartsWaitsForTheSavedDongleAndGoesOnWatchingTheCar() {
        val service = Robolectric.buildService(OttoService::class.java).create()
        service.get().onStartCommand(null, 0, 1)
        runMainUntil("the saved dongle being read back") { link.state.value.activeAdapter != null }
        runMainUntil("the service showing the watch") { shadowOf(service.get()).lastForegroundNotification != null || shadowOf(service.get()).isStoppedBySelf }
        assertFalse(shadowOf(service.get()).isStoppedBySelf)
        assertEquals("Otto is watching OBDII", shadowOf(service.get()).lastForegroundNotification.extras.getString(NotificationCompat.EXTRA_TITLE))
    }

    @Test
    fun theLogSaysWhyAndroidEndedOttoAndThatItStartedTheServiceAgain() {
        Robolectric.buildService(OttoService::class.java).create().get().onStartCommand(null, 0, 1)
        val log = File(app.cacheDir, "debug-log.txt")
        runMainUntil("both lines reaching the log") {
            val lines = app.debugLog.file.exportTo(log).readText()
            "Otto/Garage Otto ended at" in lines && "reason=${ApplicationExitInfo.REASON_LOW_MEMORY}" in lines && "Otto/Ble background service started again by Android" in lines
        }
    }
}
