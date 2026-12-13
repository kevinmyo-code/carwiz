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
import app.otto.garage.LiveLimit
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.CodeMeaning
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.obd.SaeCodeMeanings
import kotlin.math.roundToInt

private const val CHANNEL_ID = "otto_car_alerts"
private const val CODES_NOTIFICATION_ID = 5300

fun Context.postDriveAlert(alert: DriveAlert, units: Units, log: DebugLog) {
    val manager = NotificationManagerCompat.from(this)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return log.write(LogTopic.Live, "alert not shown: notifications are not allowed: $alert")
    }
    manager.createNotificationChannel(
        NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName(getString(R.string.drive_alert_channel))
            .setDescription(getString(R.string.drive_alert_channel_about))
            .build(),
    )
    val (title, text) = wordsFor(alert, units)
    val notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_otto_notification)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(openApp())
        .build()
    manager.notify(notificationId(alert), notification)
    log.write(LogTopic.Live, "alert shown: $alert")
}

private fun notificationId(alert: DriveAlert): Int = when (alert) {
    is DriveAlert.NewCodes -> CODES_NOTIFICATION_ID
    is DriveAlert.TooHigh -> CODES_NOTIFICATION_ID + 1 + alert.limit.ordinal
}

private fun Context.wordsFor(alert: DriveAlert, units: Units): Pair<String, String> = when (alert) {
    is DriveAlert.NewCodes -> codeWords(alert)
    is DriveAlert.TooHigh -> when (alert.limit) {
        LiveLimit.CoolantTemperature -> getString(R.string.drive_alert_hot) to getString(R.string.drive_alert_hot_text, temperature(alert.value, units))
    }
}

private fun Context.codeWords(alert: DriveAlert.NewCodes): Pair<String, String> {
    val only = alert.codes.singleOrNull() ?: return getString(R.string.drive_alert_codes, alert.codes.size) to alert.codes.joinToString { it.code.value }
    val title = getString(if (only.kind == CodeKind.Pending) R.string.drive_alert_pending_code else R.string.drive_alert_code, only.code.value)
    val meaning = when (val known = SaeCodeMeanings.of(only.code)) {
        is CodeMeaning.Known -> known.text
        CodeMeaning.Unknown -> getString(R.string.code_meaning_unknown)
    }
    return title to meaning
}

private fun temperature(celsius: Double, units: Units): String =
    "${units.temperature.fromCelsius(celsius).roundToInt()} ${units.temperature.symbol}"
