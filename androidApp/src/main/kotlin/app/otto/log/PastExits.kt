package app.otto.log

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Instant

fun DebugLog.writePastExits(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    context.getSystemService(ActivityManager::class.java)
        .getHistoricalProcessExitReasons(context.packageName, ANY_PROCESS, EXITS_LOGGED)
        .forEach { exit ->
            val at = Instant.fromEpochMilliseconds(exit.timestamp)
            write(LogTopic.Garage, "Otto ended at $at reason=${exit.reason} status=${exit.status} importance=${exit.importance} description=${exit.description}")
        }
}

private const val ANY_PROCESS = 0
private const val EXITS_LOGGED = 3
