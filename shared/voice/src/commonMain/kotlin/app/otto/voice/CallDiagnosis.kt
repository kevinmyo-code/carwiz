package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.TroubleCodeFormat

data class CallDiagnosis(val codes: List<String>, val kinds: List<RepairKind>) {
    init {
        require(codes.isNotEmpty() && codes.all(TroubleCodeFormat::matches)) { "a diagnosis names the trouble codes discussed: $codes" }
        require(kinds.size in 1..MOST_KINDS) { "a diagnosis ranks 1 to $MOST_KINDS repair kinds, not ${kinds.size}" }
    }

    companion object {
        const val MOST_KINDS = 5
    }
}
