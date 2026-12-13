package app.otto.background

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import app.otto.garage.DriveAlert
import app.otto.garage.LiveLimit
import app.otto.garage.NewCode
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = FakeBackgroundApp::class)
class DriveAlertNotificationTest {
    private val app = RuntimeEnvironment.getApplication() as Application
    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val notifications = shadowOf(manager)
    private val overheating = DriveAlert.TooHigh(LiveLimit.CoolantTemperature, 116.0)

    private fun allow() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    private fun code(text: String, kind: CodeKind = CodeKind.Stored) = NewCode(DtcCode.parse(text)!!, kind)

    private fun Notification.title() = extras.getString(NotificationCompat.EXTRA_TITLE)

    private fun Notification.text() = extras.getString(NotificationCompat.EXTRA_TEXT)

    private fun posted(): List<Notification> = notifications.allNotifications

    @Test
    fun overheatingPostsAnAlertInThePhonesUnits() {
        allow()
        app.postDriveAlert(overheating, Units.UsCustomary, log)
        val alert = posted().single()
        assertEquals("Engine running hot", alert.title())
        assertEquals("Coolant at 241 °F. Pull over when it is safe and switch the engine off.", alert.text())
        assertEquals(NotificationManager.IMPORTANCE_HIGH, manager.getNotificationChannel(alert.channelId).importance)
        assertTrue(alert.contentIntent != null)
    }

    @Test
    fun aNewCodePostsItsMeaning() {
        allow()
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301"))), Units.Metric, log)
        val alert = posted().single()
        assertEquals("New code P0301", alert.title())
        assertEquals("Cylinder 1 Misfire Detected", alert.text())
    }

    @Test
    fun aNewPendingCodeSaysItIsPending() {
        allow()
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301", CodeKind.Pending))), Units.Metric, log)
        assertEquals("New pending code P0301", posted().single().title())
    }

    @Test
    fun severalNewCodesPostOneAlert() {
        allow()
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301"), code("P0302", CodeKind.Pending))), Units.Metric, log)
        val alert = posted().single()
        assertEquals("2 new codes", alert.title())
        assertEquals("P0301, P0302", alert.text())
    }

    @Test
    fun anAlertAndALaterOneOfTheOtherKindBothStay() {
        allow()
        app.postDriveAlert(overheating, Units.Metric, log)
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301"))), Units.Metric, log)
        assertEquals(2, posted().size)
    }

    @Test
    fun withNotificationsDeniedNothingIsPostedAndTheLogSaysSo() {
        app.postDriveAlert(overheating, Units.Metric, log)
        assertEquals(emptyList(), posted())
        assertTrue(lines.any { it.startsWith("Otto/Live alert not shown: notifications are not allowed") }, lines.joinToString("\n"))
    }
}
