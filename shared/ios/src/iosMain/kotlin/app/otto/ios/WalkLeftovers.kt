package app.otto.ios

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic

internal class WalkLeftovers(private val log: DebugLog) {
    private val folder = PhoneFolder.unbackedUp("3d")

    fun remove() = removeIfThere(folder.path)

    fun removeAtStart() = try {
        remove()
    } catch (e: IllegalStateException) {
        log.write(LogTopic.Garage, "photos of an old walk around a car not removed: ${e.message}")
    }
}
