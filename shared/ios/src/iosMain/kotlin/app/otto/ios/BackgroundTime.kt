package app.otto.ios

import app.otto.garage.LinkState
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid

internal class BackgroundTime(private val link: Flow<LinkState>, private val log: DebugLog) {
    private var task = UIBackgroundTaskInvalid

    suspend fun run(linkChanges: Flow<Unit>) = linkChanges.collectLatest {
        begin()
        try {
            delay(LINK_HEARS_WITHIN)
            link.first { it.settled }
        } finally {
            end()
        }
    }

    private fun begin() {
        task = UIApplication.sharedApplication.beginBackgroundTaskWithName("adapter link") {
            log.write(LogTopic.Ble, "background time ran out before the link settled")
            end()
        }
        if (task == UIBackgroundTaskInvalid) log.write(LogTopic.Ble, "iOS gave no background time for the link")
    }

    private fun end() {
        if (task == UIBackgroundTaskInvalid) return
        UIApplication.sharedApplication.endBackgroundTask(task)
        task = UIBackgroundTaskInvalid
    }

    private companion object {
        val LINK_HEARS_WITHIN = 2.seconds

        val LinkState.settled: Boolean
            get() = when (this) {
                is LinkState.Connecting, is LinkState.Reconnecting -> false
                LinkState.Idle, is LinkState.Connected, is LinkState.Paused, is LinkState.Asleep, is LinkState.Lost -> true
            }
    }
}
