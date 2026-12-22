package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.obd.OutsideAir
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

data class CaseEvidence(val before: CaseSnapshot, val after: CaseSnapshot? = null) {
    companion object {
        val RECENT = 7.days
        val SCANNED_IN_THE_CALL = 1.hours
    }
}

data class CaseSnapshot(
    val asOf: Instant,
    val stored: List<DtcCode>? = null,
    val pending: List<DtcCode>? = null,
    val permanent: List<DtcCode>? = null,
    val frame: CaseFrame? = null,
    val outside: OutsideAir? = null,
    val readings: Map<LivePid, ReadingSummary>? = null,
) {
    val holdsNothing: Boolean get() = this == CaseSnapshot(asOf)

    companion object {
        internal fun of(scan: Scan?, asOf: Instant, codes: Set<DtcCode>): CaseSnapshot {
            val reads = scan?.reads ?: return CaseSnapshot(asOf)
            return CaseSnapshot(asOf, reads.stored.valueOrNull(), reads.pending.valueOrNull(), reads.permanent.valueOrNull(), scan.frameOf(codes), reads.outside)
        }
    }
}

data class CaseFrame(val code: DtcCode, val values: Map<LivePid, Double>)

internal fun SavedCar.evidenceAt(call: Instant, codes: Set<DtcCode>): CaseEvidence {
    val around = scans.filter { it.at >= call - CaseEvidence.RECENT && it.at <= call + CaseEvidence.SCANNED_IN_THE_CALL }
    val scan = around.lastOrNull { it.reads.found(codes).isNotEmpty() } ?: around.lastOrNull()
    return CaseEvidence(CaseSnapshot.of(scan, call, codes))
}

internal fun Diagnosis.after(scan: Scan?, asOf: Instant): Diagnosis = copy(evidence = evidence?.copy(after = CaseSnapshot.of(scan, asOf, codes)))

private fun Scan.frameOf(codes: Set<DtcCode>): CaseFrame? = storedFrame()?.takeIf { it.code in codes }?.let { frame ->
    CaseFrame(frame.code, frame.values.mapNotNull { (pid, read) -> read.valueOrNull()?.let { pid to it } }.toMap())
}

private fun <T> Reading<T>.valueOrNull(): T? = (this as? Reading.Read)?.value
