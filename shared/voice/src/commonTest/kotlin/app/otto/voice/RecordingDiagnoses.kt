package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

class RecordingDiagnoses(var cases: List<RepairCase> = emptyList()) : DiagnosisBook {
    val saved = mutableListOf<Triple<CarId, Instant, CallDiagnosis>>()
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

    override suspend fun save(car: CarId, call: Instant, diagnosis: CallDiagnosis) {
        check(!saveFails) { "the garage file is not writable" }
        saved += Triple(car, call, diagnosis)
    }
}
