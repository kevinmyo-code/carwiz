package app.otto.voice

import app.otto.model.rounded
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

internal object DriveHistoryReport {
    const val MOST_DAYS = 7

    const val NO_CAR = "No drive history: no car is in the app yet, so no drive has been recorded."

    private const val RECORDED_HOW = "Drives are recorded only while the adapter is plugged in and linked to the phone."

    private const val HOW_TO_USE =
        "Say what the readings mean for the user's question, such as whether the engine warmed up fully, and that they come from recorded drives."

    fun of(read: RecordedDrives, asOf: Instant, zone: TimeZone): String = when (read) {
        RecordedDrives.NoCar -> NO_CAR
        is RecordedDrives.NoneRecorded ->
            "No drives of the user's car were recorded in the last ${days(read.days)}. $RECORDED_HOW Say so, and help from the codes and what the user describes."
        is RecordedDrives.NoneReadable ->
            "The app has ${drives(read.unreadable)} from the last ${days(read.days)}, but none could be read. Say the recorded drives could " +
                "not be read, and never treat that as normal readings."
        is RecordedDrives.Recorded -> recorded(read, asOf, zone)
    }

    private fun recorded(read: RecordedDrives.Recorded, asOf: Instant, zone: TimeZone): String = buildList {
        add(
            "Recorded drives of the user's car over the last ${days(read.days)}, newest first. These are readings saved during past drives, " +
                "not live data, and they need no adapter.",
        )
        read.driven.sortedByDescending(DrivenDay::date).take(MOST_DAYS).forEach { add(line(it, asOf, zone)) }
        (read.driven.size - MOST_DAYS).takeIf { it > 0 }?.let { add(if (it == 1) "1 older day with drives is not listed." else "$it older days with drives are not listed.") }
        if (read.unreadable > 0) add("${read.unreadable} more ${recordedDrives(read.unreadable)} could not be read, so this history is missing ${if (read.unreadable == 1) "it" else "them"}.")
        add(HOW_TO_USE)
    }.joinToString("\n")

    private fun line(day: DrivenDay, asOf: Instant, zone: TimeZone): String {
        val count = "${day.drives} ${if (day.drives == 1) "drive" else "drives"}, ${minutes(day)}."
        val readings = day.readings.takeIf { it.isNotEmpty() }?.joinToString("; ", prefix = " ", postfix = ".") { it.said() }.orEmpty()
        val codes = day.codesSet.takeIf { it.isNotEmpty() }?.joinToString(prefix = " Codes set: ", postfix = ".") { "${it.code} at ${clock(it.at, zone)}" }.orEmpty()
        return "- ${day.date}, ${DayAge.age(day.date.atStartOfDayIn(zone), asOf, zone)}: $count$readings$codes"
    }

    private fun minutes(day: DrivenDay): String = day.driven.inWholeMinutes.takeIf { it > 0 }?.let { "$it min" } ?: "under 1 min"

    private fun ReadingSpread.said(): String = "$name ${figure(low)} to ${figure(high)} $unit, average ${figure(average)} $unit${averageMeans?.let { " (${it.words})" }.orEmpty()}"

    private fun ReadingSpread.figure(value: Double): String = value.rounded(decimals, signed)

    private fun clock(at: Instant, zone: TimeZone): String = at.toLocalDateTime(zone).time.let { "${two(it.hour)}:${two(it.minute)}" }

    private fun two(number: Int): String = number.toString().padStart(2, '0')

    private fun days(count: Int): String = if (count == 1) "day" else "$count days"

    private fun drives(count: Int): String = "$count ${recordedDrives(count)}"

    private fun recordedDrives(count: Int): String = if (count == 1) "recorded drive" else "recorded drives"
}
