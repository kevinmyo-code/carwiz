package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.math.roundToLong
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException

@Serializable
internal data class DriveRecord(
    val car: String,
    val started: Long,
    val ended: Long,
    val readings: Map<String, SeriesRecord>,
    val codesSet: List<CodeSetRecord> = emptyList(),
) {
    fun drive(): RecordedDrive {
        val parsed = readings.entries.mapNotNull { (name, series) -> LivePid.entries.firstOrNull { it.name == name }?.let { it to series.samples() } }
        return RecordedDrive(
            CarId(car),
            Instant.fromEpochSeconds(started),
            Instant.fromEpochSeconds(ended),
            parsed.toMap(),
            codesSet.map(CodeSetRecord::codeSet),
        )
    }

    companion object {
        fun of(drive: RecordedDrive) = DriveRecord(
            drive.car.value,
            drive.started.epochSeconds,
            drive.ended.epochSeconds,
            drive.readings.entries.associate { (pid, samples) -> pid.name to SeriesRecord.of(samples) },
            drive.codesSet.map(CodeSetRecord::of),
        )
    }
}

@Serializable
internal data class SeriesRecord(val secondsIn: List<Int>, val values: List<Double>) {
    fun samples(): List<DriveSample> {
        if (secondsIn.size != values.size) throw SerializationException("a series holds ${secondsIn.size} times and ${values.size} values")
        return secondsIn.zip(values, ::DriveSample)
    }

    companion object {
        private const val KEPT_PER_UNIT = 100.0

        fun of(samples: List<DriveSample>) = SeriesRecord(samples.map(DriveSample::secondsIn), samples.map { (it.value * KEPT_PER_UNIT).roundToLong() / KEPT_PER_UNIT })
    }
}

@Serializable
internal data class CodeSetRecord(val code: String, val at: Long) {
    fun codeSet() = CodeSet(DtcCode.parse(code) ?: throw SerializationException("$code is not a trouble code"), Instant.fromEpochSeconds(at))

    companion object {
        fun of(set: CodeSet) = CodeSetRecord(set.code.value, set.at.epochSeconds)
    }
}
