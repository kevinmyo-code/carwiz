package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.model.TroubleCodeFormat

data class CallDiagnosis(val codes: List<String>, val kinds: List<RepairKind>, val symptom: Symptom? = null) {
    init {
        require(codes.isEmpty() == (symptom != null)) { "a diagnosis names the trouble codes discussed or one symptom: $codes, $symptom" }
        require(codes.all(TroubleCodeFormat::matches)) { "a diagnosis names trouble codes: $codes" }
        require(kinds.size in 1..MOST_KINDS) { "a diagnosis ranks 1 to $MOST_KINDS repair kinds, not ${kinds.size}" }
    }

    fun sameProblemAs(other: CallDiagnosis): Boolean = codes.toSet() == other.codes.toSet() && symptom == other.symptom

    companion object {
        const val MOST_KINDS = 5
    }
}
