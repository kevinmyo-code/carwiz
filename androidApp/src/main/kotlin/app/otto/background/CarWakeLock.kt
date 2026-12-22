package app.otto.background

import android.content.Context
import android.os.PowerManager
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

class CarWakeLock(context: Context, private val log: DebugLog) {
    private val lock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Otto:car")
        .apply { setReferenceCounted(false) }

    suspend fun holdWhile(needed: Flow<Boolean>) = needed.collectLatest { if (it) hold() }

    private suspend fun hold() {
        lock.acquire(LONGEST_DRIVE.inWholeMilliseconds)
        log.write(LogTopic.Live, "the phone stays awake for the car")
        try {
            awaitCancellation()
        } finally {
            lock.release()
            log.write(LogTopic.Live, "the phone may sleep again")
        }
    }

    private companion object {
        val LONGEST_DRIVE = 4.hours
    }
}
