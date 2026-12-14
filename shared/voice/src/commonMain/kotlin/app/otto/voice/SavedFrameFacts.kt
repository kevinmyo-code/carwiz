package app.otto.voice

import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object SavedFrameFacts {
    const val MOST_VALUES = 5
    const val MOST_CHARS = 360

    fun line(saved: SavedFrame?, asOf: Instant, zone: TimeZone): String? {
        val frame = saved?.frame ?: return null
        val read = frame.values.mapNotNull { it.read() }
        val day = DayAge.dated(saved.readAt, asOf, zone)
        return (minOf(MOST_VALUES, read.size) downTo 1)
            .map { listed -> line(frame.code, gone(saved), day, read.take(listed)) }
            .firstOrNull { it.length <= MOST_CHARS }
    }

    private fun gone(saved: SavedFrame): String = if (saved.codeGone) " (${saved.frame.code} is no longer stored)" else ""

    private fun line(code: String, gone: String, day: String, values: List<String>): String =
        "- Saved freeze frame for $code$gone, read in the scan on $day: ${values.joinToString()}. " +
            "It is a snapshot of the moment the car stored $code, not live data, so never say the car is doing this now."

    private fun FrameValue.read(): String? = (measured as? Measured.Value)?.let { "$name ${amount(it.value)}" }
}
