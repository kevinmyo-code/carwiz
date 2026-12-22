package app.otto.obd

import kotlin.time.Instant

enum class LogTopic(val tag: String) {
    Ble("Otto/Ble"),
    Elm("Otto/Elm"),
    Scan("Otto/Scan"),
    Nearby("Otto/Nearby"),
    Live("Otto/Live"),
    Garage("Otto/Garage"),
    Voice("Otto/Voice"),
    Crash("Otto/Crash"),
}

fun interface DebugLog {
    fun write(topic: LogTopic, message: String)

    companion object {
        val Off = DebugLog { _, _ -> }
    }
}

fun logLine(at: Instant, topic: LogTopic, message: String): String = "$at ${topic.tag} $message"

fun visible(text: String): String = text.replace("\r", "\\r").replace("\n", "\\n")
