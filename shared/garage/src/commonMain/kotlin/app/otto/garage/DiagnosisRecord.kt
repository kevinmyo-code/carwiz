package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.DriverAnswer
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class DiagnosisRecord(
    val call: Long,
    val codes: List<String> = emptyList(),
    val kinds: List<String>,
    val state: String,
    val miles: Int? = null,
    val fix: ServiceEntryRecord? = null,
    val fixKind: String? = null,
    val endedAt: Long? = null,
    val codesBack: List<String> = emptyList(),
    val outcome: String? = null,
    val outcomeId: String? = null,
    val symptom: String? = null,
    val fixToldAt: Long? = null,
    val answer: DriverAnswerRecord? = null,
    val asks: List<Long> = emptyList(),
    val proof: String? = null,
) {
    fun diagnosis(): Diagnosis? {
        val codes = codes.map { DtcCode.parse(it) ?: return null }.toSet()
        val symptom = symptom?.let { Symptom.ofWire(it) ?: return null }
        val kinds = kinds.map { RepairKind.ofWire(it) ?: return null }
        if (codes.isEmpty() == (symptom == null) || kinds.isEmpty()) return null
        return Diagnosis(Instant.fromEpochMilliseconds(call), miles?.let(::Miles), codes, kinds, state() ?: return null, symptom, upload() ?: return null)
    }

    private fun state(): DiagnosisState? {
        if (state == OPEN) return DiagnosisState.Open.takeIf { fix == null && fixToldAt == null && fixKind == null && notFixed() && notJudged() }
        val fix = Fix(source() ?: return null, fixKind?.let(RepairKind::ofWire) ?: return null)
        val answer = answer?.let { it.answer() ?: return null }
        if (state == FIXED) return DiagnosisState.Fixed(fix, answer, asks.map(Instant::fromEpochMilliseconds)).takeIf { notJudged() }
        val ended = endedAt?.let(Instant::fromEpochMilliseconds) ?: return null
        val back = codesBack.map { DtcCode.parse(it) ?: return null }.toSet()
        val proof = if (proof == null) FixProof.Scan else FixProof.entries.firstOrNull { it.name == proof } ?: return null
        return when {
            asks.isNotEmpty() -> null
            state == CONFIRMED && back.isEmpty() -> DiagnosisState.Confirmed(fix, ended, proof, answer)
            state == FAILED && back.isEmpty() == (proof == FixProof.Driver) -> DiagnosisState.Failed(fix, ended, back, proof, answer)
            else -> null
        }
    }

    private fun notFixed(): Boolean = answer == null && asks.isEmpty()

    private fun notJudged(): Boolean = endedAt == null && codesBack.isEmpty() && proof == null

    private fun source(): FixSource? = when {
        fix != null && fixToldAt == null -> fix.entry()?.let(FixSource::Logged)
        fix == null && fixToldAt != null -> FixSource.Told(Instant.fromEpochMilliseconds(fixToldAt))
        else -> null
    }

    private fun upload(): OutcomeCopy? = when (outcome) {
        null -> if (state == CONFIRMED || state == FAILED) OutcomeCopy.Undecided() else OutcomeCopy.KeptOnPhone
        UNDECIDED -> OutcomeCopy.Undecided(outcomeId)
        DUE -> outcomeId?.let(OutcomeCopy::Due)
        SENT -> outcomeId?.let(OutcomeCopy::Sent) ?: OutcomeCopy.Withheld
        WITHHELD -> OutcomeCopy.Withheld
        else -> null
    }

    companion object {
        private const val OPEN = "Open"
        private const val FIXED = "Fixed"
        private const val CONFIRMED = "Confirmed"
        private const val FAILED = "Failed"
        private const val UNDECIDED = "Undecided"
        private const val DUE = "Due"
        private const val SENT = "Sent"
        private const val WITHHELD = "Withheld"

        fun of(diagnosis: Diagnosis): DiagnosisRecord = DiagnosisRecord(
            call = diagnosis.call.toEpochMilliseconds(),
            codes = diagnosis.codes.map { it.value },
            kinds = diagnosis.kinds.map { it.wire },
            state = OPEN,
            miles = diagnosis.miles?.value,
            symptom = diagnosis.symptom?.wire,
        ).withState(diagnosis.state).withUpload(diagnosis.upload)

        private fun DiagnosisRecord.withState(state: DiagnosisState): DiagnosisRecord = when (state) {
            DiagnosisState.Open -> this
            is DiagnosisState.Fixed ->
                withFix(state.fix).copy(state = FIXED, answer = state.answer?.let(DriverAnswerRecord::of), asks = state.asks.map { it.toEpochMilliseconds() })
            is DiagnosisState.Confirmed -> withEnd(state).copy(state = CONFIRMED)
            is DiagnosisState.Failed -> withEnd(state).copy(state = FAILED, codesBack = state.codesBack.map { it.value })
        }

        private fun DiagnosisRecord.withFix(fix: Fix): DiagnosisRecord = when (val source = fix.source) {
            is FixSource.Logged -> copy(fixKind = fix.kind.wire, fix = ServiceEntryRecord.of(source.entry))
            is FixSource.Told -> copy(fixKind = fix.kind.wire, fixToldAt = source.at.toEpochMilliseconds())
        }

        private fun DiagnosisRecord.withEnd(judged: DiagnosisState.Judged): DiagnosisRecord =
            withFix(judged.fix).copy(endedAt = judged.at.toEpochMilliseconds(), proof = judged.proof.name, answer = judged.answer?.let(DriverAnswerRecord::of))

        private fun DiagnosisRecord.withUpload(upload: OutcomeCopy): DiagnosisRecord = when (upload) {
            OutcomeCopy.KeptOnPhone -> this
            is OutcomeCopy.Undecided -> copy(outcome = UNDECIDED, outcomeId = upload.id)
            is OutcomeCopy.Due -> copy(outcome = DUE, outcomeId = upload.id)
            is OutcomeCopy.Sent -> copy(outcome = SENT, outcomeId = upload.id)
            OutcomeCopy.Withheld -> copy(outcome = WITHHELD)
        }

        fun diagnoses(records: List<DiagnosisRecord>): List<Diagnosis>? = records.map { it.diagnosis() ?: return null }
    }
}

@Serializable
internal data class DriverAnswerRecord(val worked: String, val at: Long, val by: String) {
    fun answer(): DriverAnswer? =
        DriverAnswer(RepairWorked.ofWire(worked) ?: return null, Instant.fromEpochMilliseconds(at), AnsweredBy.ofWire(by) ?: return null)

    companion object {
        fun of(answer: DriverAnswer) = DriverAnswerRecord(answer.worked.wire, answer.at.toEpochMilliseconds(), answer.by.wire)
    }
}
