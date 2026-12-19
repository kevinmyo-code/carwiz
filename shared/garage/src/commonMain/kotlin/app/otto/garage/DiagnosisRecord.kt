package app.otto.garage

import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class DiagnosisRecord(
    val call: Long,
    val codes: List<String>,
    val kinds: List<String>,
    val state: String,
    val miles: Int? = null,
    val fix: ServiceEntryRecord? = null,
    val fixKind: String? = null,
    val endedAt: Long? = null,
    val codesBack: List<String> = emptyList(),
) {
    fun diagnosis(): Diagnosis? {
        val codes = codes.map { DtcCode.parse(it) ?: return null }.toSet()
        val kinds = kinds.map { RepairKind.ofWire(it) ?: return null }
        if (codes.isEmpty() || kinds.isEmpty()) return null
        return Diagnosis(Instant.fromEpochMilliseconds(call), miles?.let(::Miles), codes, kinds, state() ?: return null)
    }

    private fun state(): DiagnosisState? {
        if (state == OPEN) return DiagnosisState.Open.takeIf { fix == null && fixKind == null && endedAt == null && codesBack.isEmpty() }
        val fix = Fix(fix?.entry() ?: return null, fixKind?.let(RepairKind::ofWire) ?: return null)
        val ended = endedAt?.let(Instant::fromEpochMilliseconds)
        val back = codesBack.map { DtcCode.parse(it) ?: return null }.toSet()
        return when {
            state == FIXED && ended == null && back.isEmpty() -> DiagnosisState.Fixed(fix)
            state == CONFIRMED && ended != null && back.isEmpty() -> DiagnosisState.Confirmed(fix, ended)
            state == FAILED && ended != null && back.isNotEmpty() -> DiagnosisState.Failed(fix, ended, back)
            else -> null
        }
    }

    companion object {
        private const val OPEN = "Open"
        private const val FIXED = "Fixed"
        private const val CONFIRMED = "Confirmed"
        private const val FAILED = "Failed"

        fun of(diagnosis: Diagnosis): DiagnosisRecord {
            val record = DiagnosisRecord(
                call = diagnosis.call.toEpochMilliseconds(),
                codes = diagnosis.codes.map { it.value },
                kinds = diagnosis.kinds.map { it.wire },
                state = OPEN,
                miles = diagnosis.miles?.value,
            )
            val linked = diagnosis.state as? DiagnosisState.Linked ?: return record
            val fixed = record.copy(fix = ServiceEntryRecord.of(linked.fix.entry), fixKind = linked.fix.kind.wire)
            return when (linked) {
                is DiagnosisState.Fixed -> fixed.copy(state = FIXED)
                is DiagnosisState.Confirmed -> fixed.copy(state = CONFIRMED, endedAt = linked.at.toEpochMilliseconds())
                is DiagnosisState.Failed -> fixed.copy(state = FAILED, endedAt = linked.at.toEpochMilliseconds(), codesBack = linked.codesBack.map { it.value })
            }
        }

        fun diagnoses(records: List<DiagnosisRecord>): List<Diagnosis>? = records.map { it.diagnosis() ?: return null }
    }
}
