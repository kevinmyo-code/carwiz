package app.otto.background

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.otto.R
import app.otto.garage.DriveAlert
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.math.roundToInt

private const val CHANNEL_ID = "otto_car_alerts"
private const val CODES_NOTIFICATION_ID = 5300
private const val HOT_NOTIFICATION_ID = 5301
private const val TRIM_NOTIFICATION_ID = 5302
private const val SILENT_NOTIFICATION_ID = 5303

fun Context.createDriveAlertChannel() {
    NotificationManagerCompat.from(this).createNotificationChannel(
        NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName(getString(R.string.drive_alert_channel))
            .setDescription(getString(R.string.drive_alert_channel_about))
            .build(),
    )
}

fun Context.postDriveAlert(alert: DriveAlert, units: Units, log: DebugLog, silent: Boolean = false) {
    val manager = NotificationManagerCompat.from(this)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return log.write(LogTopic.Live, "alert not shown: notifications are not allowed: $alert")
    }
    hiddenBecause(manager)?.let { return log.write(LogTopic.Live, "alert not shown: $it: $alert") }
    val (title, text) = wordsFor(alert, units)
    val notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_otto_dial)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setSilent(silent)
        .setContentIntent(openApp())
        .build()
    manager.notify(notificationId(alert), notification)
    log.write(LogTopic.Live, "alert shown${if (silent) " silently, because Otto speaks it in the call" else ""}: $alert")
}

private fun hiddenBecause(manager: NotificationManagerCompat): String? {
    val channel = manager.getNotificationChannelCompat(CHANNEL_ID)
    return when {
        !manager.areNotificationsEnabled() -> "notifications are off"
        channel == null -> "the car alerts channel does not exist"
        channel.importance == NotificationManagerCompat.IMPORTANCE_NONE -> "the car alerts channel is blocked"
        else -> null
    }
}

private fun notificationId(alert: DriveAlert): Int = when (alert) {
    is DriveAlert.NewCodes -> CODES_NOTIFICATION_ID
    is DriveAlert.Overheating -> HOT_NOTIFICATION_ID
    is DriveAlert.LongTrimMoved, is DriveAlert.TrimTotalBeyond -> TRIM_NOTIFICATION_ID
    DriveAlert.CarWentSilent -> SILENT_NOTIFICATION_ID
}

private fun Context.wordsFor(alert: DriveAlert, units: Units): Pair<String, String> = when (alert) {
    is DriveAlert.NewCodes -> codeWords(alert)
    is DriveAlert.Overheating -> getString(R.string.drive_alert_hot) to getString(R.string.drive_alert_hot_text, temperature(alert.celsius, units))
    is DriveAlert.LongTrimMoved ->
        getString(R.string.drive_alert_trim_moved) to getString(R.string.drive_alert_trim_moved_text, alert.bank.number, trim(alert.from), trim(alert.to))
    is DriveAlert.TrimTotalBeyond ->
        getString(R.string.drive_alert_trim_total, trim(alert.total)) to
            getString(if (alert.total > 0) R.string.drive_alert_trim_lean_text else R.string.drive_alert_trim_rich_text, alert.bank.number)
    DriveAlert.CarWentSilent -> getString(R.string.drive_alert_silent) to getString(R.string.drive_alert_silent_text)
}

private fun Context.codeWords(alert: DriveAlert.NewCodes): Pair<String, String> {
    val only = alert.codes.singleOrNull() ?: return getString(R.string.drive_alert_codes, alert.codes.size) to alert.codes.joinToString { it.code.value }
    val title = getString(if (only.kind == CodeKind.Pending) R.string.drive_alert_pending_code else R.string.drive_alert_code, only.code.value)
    val meaning = when (val known = CodeMeanings.of(only.code, null)) {
        is CodeMeaning.Known -> known.text
        is CodeMeaning.MakerKnown, is CodeMeaning.MakerSpecific, CodeMeaning.Unknown -> getString(R.string.code_meaning_unknown)
    }
    return title to meaning
}

private fun trim(percent: Double): String {
    val whole = percent.roundToInt()
    return "${if (whole > 0) "+" else ""}$whole %"
}

private fun temperature(celsius: Double, units: Units): String =
    "${units.temperature.fromCelsius(celsius).roundToInt()} ${units.temperature.symbol}"
