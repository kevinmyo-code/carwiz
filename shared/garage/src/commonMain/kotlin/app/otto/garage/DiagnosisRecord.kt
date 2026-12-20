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
    val outcome: String? = null,
    val outcomeId: String? = null,
) {
    fun diagnosis(): Diagnosis? {
        val codes = codes.map { DtcCode.parse(it) ?: return null }.toSet()
        val kinds = kinds.map { RepairKind.ofWire(it) ?: return null }
        if (codes.isEmpty() || kinds.isEmpty()) return null
        return Diagnosis(Instant.fromEpochMilliseconds(call), miles?.let(::Miles), codes, kinds, state() ?: return null)
    }

    private fun state(): DiagnosisState? {
        if (state == OPEN) return DiagnosisState.Open.takeIf { fix == null && fixKind == null && endedAt == null && codesBack.isEmpty() && outcome == null }
        val fix = Fix(fix?.entry() ?: return null, fixKind?.let(RepairKind::ofWire) ?: return null)
        val ended = endedAt?.let(Instant::fromEpochMilliseconds)
        val back = codesBack.map { DtcCode.parse(it) ?: return null }.toSet()
        return when {
            state == FIXED && ended == null && back.isEmpty() && outcome == null -> DiagnosisState.Fixed(fix)
            state == CONFIRMED && ended != null && back.isEmpty() -> DiagnosisState.Confirmed(fix, ended, outcomeCopy() ?: return null)
            state == FAILED && ended != null && back.isNotEmpty() -> DiagnosisState.Failed(fix, ended, back, outcomeCopy() ?: return null)
            else -> null
        }
    }

    private fun outcomeCopy(): OutcomeCopy? = when (outcome) {
        null -> OutcomeCopy.Undecided.takeIf { outcomeId == null }
        DUE -> outcomeId?.let(OutcomeCopy::Due)
        SENT -> OutcomeCopy.Sent.takeIf { outcomeId == null }
        WITHHELD -> OutcomeCopy.Withheld.takeIf { outcomeId == null }
        else -> null
    }

    companion object {
        private const val OPEN = "Open"
        private const val FIXED = "Fixed"
        private const val CONFIRMED = "Confirmed"
        private const val FAILED = "Failed"
        private const val DUE = "Due"
        private const val SENT = "Sent"
        private const val WITHHELD = "Withheld"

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
            val judged = linked as? DiagnosisState.Judged ?: return fixed.copy(state = FIXED)
            val ended = fixed.copy(endedAt = judged.at.toEpochMilliseconds()).withCopy(judged.copy)
            return when (judged) {
                is DiagnosisState.Confirmed -> ended.copy(state = CONFIRMED)
                is DiagnosisState.Failed -> ended.copy(state = FAILED, codesBack = judged.codesBack.map { it.value })
            }
        }

        private fun DiagnosisRecord.withCopy(outcomeCopy: OutcomeCopy): DiagnosisRecord = when (outcomeCopy) {
            OutcomeCopy.Undecided -> this
            is OutcomeCopy.Due -> copy(outcome = DUE, outcomeId = outcomeCopy.id)
            OutcomeCopy.Sent -> copy(outcome = SENT)
            OutcomeCopy.Withheld -> copy(outcome = WITHHELD)
        }

        fun diagnoses(records: List<DiagnosisRecord>): List<Diagnosis>? = records.map { it.diagnosis() ?: return null }
    }
}
