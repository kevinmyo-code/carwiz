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
) {
    fun diagnosis(): Diagnosis? {
        val state = when (state) {
            OPEN -> DiagnosisState.Open
            else -> return null
        }
        val codes = codes.map { DtcCode.parse(it) ?: return null }.toSet()
        val kinds = kinds.map { RepairKind.ofWire(it) ?: return null }
        if (codes.isEmpty() || kinds.isEmpty()) return null
        return Diagnosis(Instant.fromEpochMilliseconds(call), miles?.let(::Miles), codes, kinds, state)
    }

    companion object {
        private const val OPEN = "Open"

        fun of(diagnosis: Diagnosis) = DiagnosisRecord(
            call = diagnosis.call.toEpochMilliseconds(),
            codes = diagnosis.codes.map { it.value },
            kinds = diagnosis.kinds.map { it.wire },
            state = when (diagnosis.state) {
                DiagnosisState.Open -> OPEN
            },
            miles = diagnosis.miles?.value,
        )

        fun diagnoses(records: List<DiagnosisRecord>): List<Diagnosis>? = records.map { it.diagnosis() ?: return null }
    }
}
