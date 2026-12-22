package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import kotlin.time.Instant

data class RepairDone(val kind: RepairKind, val symptom: Symptom? = null)

data class RepairCase(val diagnosedOn: Instant, val diagnosis: CallDiagnosis, val repair: RepairKind? = null, val toAsk: Boolean = false) {
    val done: RepairDone? get() = repair?.let { RepairDone(it, diagnosis.symptom) }
}

data class RepairAnswer(val case: RepairCase, val kind: RepairKind, val worked: RepairWorked)
