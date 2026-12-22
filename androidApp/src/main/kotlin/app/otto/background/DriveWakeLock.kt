package app.otto.background

import android.content.Context
import android.os.PowerManager
import app.otto.garage.WatchIntervals
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.TimeMark
import kotlinx.coroutines.flow.Flow

class DriveWakeLock(context: Context, private val log: DebugLog) {
    private val lock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Otto:drive")
        .apply { setReferenceCounted(false) }

    suspend fun holdWhileDriving(checkedAt: Flow<TimeMark?>) {
        try {
            checkedAt.collect { at -> if (at == null) letSleep() else stayAwake() }
        } finally {
            letSleep()
        }
    }

    private fun stayAwake() {
        if (!lock.isHeld) log.write(LogTopic.Live, "the phone stays awake for the drive")
        lock.acquire(AWAKE_AFTER_A_CHECK.inWholeMilliseconds)
    }

    private fun letSleep() {
        if (!lock.isHeld) return
        lock.release()
        log.write(LogTopic.Live, "the phone may sleep again")
    }

    private companion object {
        val AWAKE_AFTER_A_CHECK = WatchIntervals.SILENT_CAR_EVERY * 5
    }
}
