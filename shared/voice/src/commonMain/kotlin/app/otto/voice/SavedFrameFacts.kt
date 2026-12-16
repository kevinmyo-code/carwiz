package app.otto.voice

import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object SavedFrameFacts {
    const val MOST_VALUES = 5
    const val MOST_CHARS = 380

    val RULE =
        "When no adapter is connected and the car facts give a saved freeze frame, answer a question about what the car " +
            "was doing when a code set or the light came on from that frame, as what the car recorded when it stored the " +
            "code. It needs no adapter, so for that question do not say that live data is missing or offer to connect."

    fun given(car: CarSnapshot): Boolean = (car as? CarSnapshot.Scanned)?.savedFrame?.let(::readValues).orEmpty().isNotEmpty()

    fun line(saved: SavedFrame?, asOf: Instant, zone: TimeZone): String? {
        val frame = saved?.frame ?: return null
        val read = readValues(saved)
        val day = DayAge.dated(saved.readAt, asOf, zone)
        return (minOf(MOST_VALUES, read.size) downTo 1)
            .map { listed -> line(frame.code, gone(saved), day, read.take(listed)) }
            .firstOrNull { it.length <= MOST_CHARS }
    }

    private fun gone(saved: SavedFrame): String = if (saved.codeGone) "${saved.frame.code} is no longer stored. " else ""

    private fun line(code: String, gone: String, day: String, values: List<String>): String =
        "- Saved freeze frame: when the car stored $code, it recorded ${values.joinToString()}. Read in the scan on $day. " +
            "${gone}It is a snapshot from when the car stored $code, not live data, so never say the car is doing this now."

    private fun readValues(saved: SavedFrame): List<String> = saved.frame.values.mapNotNull { it.read() }

    private fun FrameValue.read(): String? = (measured as? Measured.Value)?.let { "$name ${amount(it.value)}" }
}
