package app.otto.voice

import kotlin.concurrent.Volatile

class DriveCallWatch {
    @Volatile private var watching = false

    fun speaks(alert: CarAlert): Boolean = watching || alert.kind.spokenUnasked

    fun answer(arguments: Map<String, String>): String = when (arguments[ARGUMENT]) {
        ON -> WATCHING.also { watching = true }
        OFF -> STOPPED.also { watching = false }
        else -> "Not changed: $ARGUMENT must be $ON or $OFF."
    }

    companion object {
        const val ARGUMENT = "watch"
        const val ON = "on"
        const val OFF = "off"
        private const val WATCHING = "Watching the drive until the call ends. The app tells you when a new trouble code sets, the engine " +
            "runs hot, a fuel trim moves a lot, or the car stops answering, and you tell the user then. Say so in a few words, and " +
            "promise no regular check-ins."
        private const val STOPPED = "Stopped watching the drive. The app still tells you if the engine runs hot."
    }
}
