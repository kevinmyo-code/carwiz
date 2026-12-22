package app.otto.background

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.otto.MainActivity
import app.otto.R

const val RECALL_CHANNEL_ID = "recalls"
private const val RECALL_NOTIFICATION_ID = 5400

fun Context.createRecallChannel() {
    NotificationManagerCompat.from(this).createNotificationChannel(
        NotificationChannelCompat.Builder(RECALL_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(getString(R.string.recall_channel))
            .setDescription(getString(R.string.recall_channel_about))
            .build(),
    )
}

fun Context.postRecall(title: String, text: String, data: Map<String, String>, tag: String?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    val notification = NotificationCompat.Builder(this, RECALL_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_otto_dial)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setAutoCancel(true)
        .setContentIntent(openRecall(data))
        .build()
    NotificationManagerCompat.from(this).notify(tag, RECALL_NOTIFICATION_ID, notification)
}

private fun Context.openRecall(data: Map<String, String>): PendingIntent {
    val open = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .apply { data.forEach { (key, value) -> putExtra(key, value) } }
    return PendingIntent.getActivity(this, data.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}
