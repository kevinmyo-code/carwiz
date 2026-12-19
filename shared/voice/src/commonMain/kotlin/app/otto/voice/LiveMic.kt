package app.otto.voice

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

class LiveMic(private val send: (AudioWindow) -> Unit) {
    private val lock = SynchronizedObject()
    private val recent = ArrayDeque<AudioWindow>()
    private var open = false

    fun heard(window: AudioWindow) = synchronized(lock) {
        if (open) return@synchronized send(window)
        recent.addLast(window)
        if (recent.size > TurnDetector.MAX_PRE_ROLL_WINDOWS) recent.removeFirst()
    }

    fun open(preRollWindows: Int) = synchronized(lock) {
        recent.takeLast(preRollWindows).forEach(send)
        recent.clear()
        open = true
    }

    fun close() = synchronized(lock) {
        open = false
    }
}
