package app.otto.voice

import android.content.Context
import android.os.PowerManager
import kotlin.time.Duration.Companion.hours

class ScreenAtEar(context: Context, private val log: VoiceLog) {
    private val power = context.getSystemService(PowerManager::class.java)
    private val lock = if (power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
        power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "Otto:ear").apply { setReferenceCounted(false) }
    } else {
        null
    }

    @Synchronized
    fun earpiece(inUse: Boolean) {
        if (lock == null || lock.isHeld == inUse) return
        if (inUse) lock.acquire(LONGEST_CALL.inWholeMilliseconds) else lock.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
        log.write("screen goes dark at the ear=$inUse")
    }

    private companion object {
        val LONGEST_CALL = 4.hours
    }
}
