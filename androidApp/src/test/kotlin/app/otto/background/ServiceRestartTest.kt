package app.otto.background

import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import app.otto.OttoApplication
import app.otto.RestartedOttoApplication
import app.otto.garage.activeAdapter
import app.otto.runMainUntil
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
}
