package app.otto.background

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.otto.MainActivity
import app.otto.R

private const val CHANNEL_ID = "otto_running"

enum class NotificationAction(val id: String, val label: Int) {
    HangUp("app.otto.action.HANG_UP", R.string.hang_up),
    Disconnect("app.otto.action.DISCONNECT", R.string.disconnect),
}

fun Context.createBackgroundChannel() {
    val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
        .setName(getString(R.string.background_channel))
        .setDescription(getString(R.string.background_channel_about))
        .build()
    NotificationManagerCompat.from(this).createNotificationChannel(channel)
}

fun Context.backgroundNotification(work: BackgroundWork): Notification {
    val onCall = work.call != null
    val action = if (onCall) NotificationAction.HangUp else NotificationAction.Disconnect
    return NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_otto_notification)
        .setContentTitle(if (onCall) getString(R.string.background_call) else getString(R.string.background_watching, work.watching?.car))
        .setContentText(if (onCall) getString(R.string.background_call_text) else work.watching?.let { watchingText(it) })
        .setCategory(if (onCall) NotificationCompat.CATEGORY_CALL else NotificationCompat.CATEGORY_SERVICE)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentIntent(openApp())
        .addAction(0, getString(action.label), serviceAction(action))
        .build()
}

private fun Context.watchingText(watching: Watching): String =
    getString(if (watching.connected) R.string.background_watching_connected else R.string.background_watching_waiting, watching.adapter)

private fun Context.openApp(): PendingIntent {
    val open = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

private fun Context.serviceAction(action: NotificationAction): PendingIntent {
    val intent = Intent(this, OttoService::class.java).setAction(action.id)
    return PendingIntent.getService(this, action.ordinal + 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}
