package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

interface DriveHistoryBook {
    suspend fun lastDays(days: Int): RecordedDrives
}

sealed interface RecordedDrives {
    data object NoCar : RecordedDrives

    data class NoneRecorded(val days: Int) : RecordedDrives

    data class NoneReadable(val days: Int, val unreadable: Int) : RecordedDrives

    data class Recorded(val days: Int, val driven: List<DrivenDay>, val unreadable: Int) : RecordedDrives {
        init {
            require(driven.isNotEmpty()) { "a history with no driven day is NoneRecorded or NoneReadable" }
        }
    }
}

data class DrivenDay(val date: LocalDate, val drives: Int, val driven: Duration, val readings: List<ReadingSpread>, val codesSet: List<CodeSetOn>)

data class ReadingSpread(
    val name: String,
    val unit: String,
    val decimals: Int,
    val low: Double,
    val average: Double,
    val high: Double,
    val signed: Boolean = false,
    val averageMeans: GaugeMeaning? = null,
)

data class CodeSetOn(val code: String, val at: Instant)
