package app.otto.background

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import app.otto.garage.DriveAlert
import app.otto.garage.FuelBank
import app.otto.garage.NewCode
import app.otto.graph.AlertedCar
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
    private val overheating = DriveAlert.Overheating(116.0)

    private fun allow() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.createDriveAlertChannel()
    }

    private fun assertNotShownBecause(reason: String) {
        app.postDriveAlert(overheating, null, Units.Metric, log)
        assertEquals(emptyList(), posted())
        assertTrue(lines.any { it.startsWith("Otto/Live alert not shown: $reason") }, lines.joinToString("\n"))
        assertTrue(lines.none { "alert shown" in it }, lines.joinToString("\n"))
    }

    private fun code(text: String, kind: CodeKind = CodeKind.Stored) = NewCode(DtcCode.parse(text)!!, kind)

    private fun Notification.title() = extras.getString(NotificationCompat.EXTRA_TITLE)

    private fun Notification.text() = extras.getString(NotificationCompat.EXTRA_TEXT)

    private fun posted(): List<Notification> = notifications.allNotifications

    @Test
    fun overheatingPostsAnAlertInThePhonesUnits() {
        allow()
        app.postDriveAlert(overheating, null, Units.UsCustomary, log)
        val alert = posted().single()
        assertEquals("Engine running hot", alert.title())
        assertEquals("Coolant at 241 °F. Pull over when it is safe and switch the engine off.", alert.text())
        assertEquals(NotificationManager.IMPORTANCE_HIGH, manager.getNotificationChannel(alert.channelId).importance)
        assertTrue(alert.contentIntent != null)
    }

    @Test
    fun anAlertNamesItsCar() {
        allow()
        app.postDriveAlert(overheating, AlertedCar("Truck", "Ford"), Units.Metric, log)
        assertEquals("Truck", posted().single().extras.getString(NotificationCompat.EXTRA_SUB_TEXT))
    }

    @Test
    fun takingDownTheHotAlertLeavesTheOthersUp() {
        allow()
        app.postDriveAlert(overheating, null, Units.Metric, log)
        app.postDriveAlert(DriveAlert.CarWentSilent, null, Units.Metric, log)
        app.takeDownHotEngineAlert()
        assertEquals("Car stopped answering", posted().single().title())
    }

    @Test
    fun anAlertOttoSpeaksInTheCallPostsSilentlyAndOneHeDoesNotPostsWithSound() {
        allow()
        app.postDriveAlert(overheating, null, Units.Metric, log, silent = true)
        assertEquals(Notification.GROUP_ALERT_SUMMARY, posted().single().groupAlertBehavior)
        manager.cancelAll()
        app.postDriveAlert(overheating, null, Units.Metric, log)
        assertEquals(Notification.GROUP_ALERT_ALL, posted().single().groupAlertBehavior)
        assertTrue(lines.any { "alert shown silently" in it }, lines.joinToString("\n"))
    }

    @Test
    fun aNewCodePostsItsMeaning() {
        allow()
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301"))), null, Units.Metric, log)
        val alert = posted().single()
        assertEquals("New code P0301", alert.title())
        assertEquals("Cylinder 1 Misfire Detected", alert.text())
    }

    @Test
    fun aNewMakerCodePostsTheMeaningForTheCarsMake() {
        allow()
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P1000"))), AlertedCar("Truck", "Ford"), Units.Metric, log)
        assertEquals("OBD System Readiness Test Not Complete. Source: a public Ford code list.", posted().single().text())
    }

    @Test
    fun aNewPendingCodeSaysItIsPending() {
        allow()
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301", CodeKind.Pending))), null, Units.Metric, log)
        assertEquals("New pending code P0301", posted().single().title())
    }

    @Test
    fun severalNewCodesPostOneAlert() {
        allow()
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301"), code("P0302", CodeKind.Pending))), null, Units.Metric, log)
        val alert = posted().single()
        assertEquals("2 new codes", alert.title())
        assertEquals("P0301, P0302", alert.text())
    }

    @Test
    fun withNotificationsDeniedNothingIsPostedAndTheLogSaysSo() {
        app.createDriveAlertChannel()
        assertNotShownBecause("notifications are not allowed")
    }

    @Test
    fun withNotificationsOffForTheAppNothingIsPostedAndTheLogSaysSo() {
        allow()
        notifications.setNotificationsEnabled(false)
        assertNotShownBecause("notifications are off")
    }

    @Test
    fun withTheCarAlertsChannelBlockedNothingIsPostedAndTheLogSaysSo() {
        allow()
        val carAlerts = manager.notificationChannels.single()
        manager.createNotificationChannel(NotificationChannel(carAlerts.id, carAlerts.name, NotificationManager.IMPORTANCE_NONE))
        assertNotShownBecause("the car alerts channel is blocked")
    }

    @Test
    fun withoutTheChannelNothingIsPostedAndTheLogSaysSo() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertNotShownBecause("the car alerts channel does not exist")
    }

    @Test
    fun theAppMakesTheCarAlertsChannelWithHighImportance() {
        app.createDriveAlertChannel()
        assertEquals(NotificationManager.IMPORTANCE_HIGH, manager.notificationChannels.single().importance)
    }

    @Test
    fun aLongTermTrimMovePostsTheBankAndBothValues() {
        allow()
        app.postDriveAlert(DriveAlert.LongTrimMoved(FuelBank.One, from = 2.3, to = 14.1), null, Units.Metric, log)
        val alert = posted().single()
        assertEquals("Fuel trim moved", alert.title())
        assertEquals("Bank 1 long-term fuel trim went from +2 % to +14 % on this drive.", alert.text())
    }

    @Test
    fun aLeanTotalTrimSaysTheComputerIsAddingFuel() {
        allow()
        app.postDriveAlert(DriveAlert.TrimTotalBeyond(FuelBank.Two, total = 27.4), null, Units.Metric, log)
        val alert = posted().single()
        assertEquals("Fuel trim at +27 %", alert.title())
        assertEquals("Bank 2 is running lean, so the engine computer is adding fuel.", alert.text())
    }

    @Test
    fun aRichTotalTrimSaysTheComputerIsCuttingFuel() {
        allow()
        app.postDriveAlert(DriveAlert.TrimTotalBeyond(FuelBank.One, total = -26.0), null, Units.Metric, log)
        val alert = posted().single()
        assertEquals("Fuel trim at -26 %", alert.title())
        assertEquals("Bank 1 is running rich, so the engine computer is cutting fuel.", alert.text())
    }

    @Test
    fun aSilentCarPostsTheAdapterCheckWithoutNamingTheAdapter() {
        allow()
        app.postDriveAlert(DriveAlert.CarWentSilent, null, Units.Metric, log)
        val alert = posted().single()
        assertEquals("Car stopped answering", alert.title())
        assertEquals("Otto lost the car's data while you were driving. When it is safe, check that the adapter sits firmly in its port.", alert.text())
    }

    @Test
    fun eachKindOfAlertKeepsItsOwnNotification() {
        allow()
        app.postDriveAlert(overheating, null, Units.Metric, log)
        app.postDriveAlert(DriveAlert.NewCodes(listOf(code("P0301"))), null, Units.Metric, log)
        app.postDriveAlert(DriveAlert.LongTrimMoved(FuelBank.One, from = 0.0, to = 12.0), null, Units.Metric, log)
        app.postDriveAlert(DriveAlert.TrimTotalBeyond(FuelBank.One, total = 26.0), null, Units.Metric, log)
        app.postDriveAlert(DriveAlert.CarWentSilent, null, Units.Metric, log)
        assertEquals(setOf("Engine running hot", "New code P0301", "Fuel trim at +26 %", "Car stopped answering"), posted().map { it.title() }.toSet())
        assertEquals(4, posted().size)
    }
}
