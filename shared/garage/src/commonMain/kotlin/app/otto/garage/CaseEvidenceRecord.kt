package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class CaseEvidenceRecord(val before: CaseSnapshotRecord, val after: CaseSnapshotRecord? = null) {
    fun evidence() = CaseEvidence(before.snapshot(), after?.snapshot())

    companion object {
        fun of(evidence: CaseEvidence) = CaseEvidenceRecord(CaseSnapshotRecord.of(evidence.before), evidence.after?.let(CaseSnapshotRecord::of))
    }
}

@Serializable
internal data class CaseSnapshotRecord(
    val asOf: Long,
    val stored: List<String>? = null,
    val pending: List<String>? = null,
    val permanent: List<String>? = null,
    val frame: CaseFrameRecord? = null,
    val outside: OutsideAirRecord? = null,
    val readings: Map<String, ReadingSummaryRecord>? = null,
) {
    fun snapshot() = CaseSnapshot(
        Instant.fromEpochMilliseconds(asOf),
        stored?.let(::parseCodes),
        pending?.let(::parseCodes),
        permanent?.let(::parseCodes),
        frame?.frame(),
        outside?.air(),
        readings?.byReading(ReadingSummaryRecord::summary),
    )

    companion object {
        fun of(snapshot: CaseSnapshot) = CaseSnapshotRecord(
            snapshot.asOf.toEpochMilliseconds(),
            snapshot.stored?.let(::codeTexts),
            snapshot.pending?.let(::codeTexts),
            snapshot.permanent?.let(::codeTexts),
            snapshot.frame?.let(CaseFrameRecord::of),
            snapshot.outside?.let(OutsideAirRecord::of),
            snapshot.readings?.byName(ReadingSummaryRecord::of),
        )
    }
}

@Serializable
internal data class CaseFrameRecord(val code: String, val values: Map<String, Double>) {
    fun frame(): CaseFrame? = DtcCode.parse(code)?.let { CaseFrame(it, values.byReading { value -> value }) }

    companion object {
        fun of(frame: CaseFrame) = CaseFrameRecord(frame.code.value, frame.values.byName { it })
    }
}

@Serializable
internal data class ReadingSummaryRecord(val low: Double, val middle: Double, val high: Double, val samples: Int) {
    fun summary() = ReadingSummary(low, middle, high, samples)

    companion object {
        fun of(summary: ReadingSummary) = ReadingSummaryRecord(summary.low, summary.middle, summary.high, summary.samples)
    }
}

private fun <T, R> Map<String, T>.byReading(value: (T) -> R): Map<LivePid, R> =
    entries.mapNotNull { (name, saved) -> LivePid.entries.firstOrNull { it.name == name }?.let { it to value(saved) } }.toMap()

private fun <T, R> Map<LivePid, T>.byName(record: (T) -> R): Map<String, R> = entries.associate { (pid, value) -> pid.name to record(value) }
