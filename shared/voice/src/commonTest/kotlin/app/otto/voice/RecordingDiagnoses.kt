package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

data class SavedDiagnosis(val car: CarId, val call: Instant, val diagnosis: CallDiagnosis, val appVersion: String?)

class RecordingDiagnoses(var cases: List<RepairCase> = emptyList()) : DiagnosisBook {
    val saved = mutableListOf<SavedDiagnosis>()
    val asked = mutableListOf<Pair<Instant, RepairCase>>()
    val answers = mutableListOf<Pair<Instant, RepairAnswer>>()
    var saveFails = false

    override suspend fun casesBefore(car: CarId, call: Instant): List<RepairCase> = cases.filter { it.diagnosedOn < call }

    override suspend fun asked(car: CarId, call: Instant, case: RepairCase) {
        asked += call to case
    }

    override suspend fun answered(car: CarId, call: Instant, answer: RepairAnswer) {
        answers += call to answer
    }

    override suspend fun save(car: CarId, call: Instant, diagnosis: CallDiagnosis, appVersion: String?) {
        check(!saveFails) { "the garage file is not writable" }
        saved += SavedDiagnosis(car, call, diagnosis, appVersion)
    }
}
