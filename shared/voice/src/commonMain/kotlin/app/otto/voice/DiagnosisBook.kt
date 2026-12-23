package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

interface DiagnosisBook {
    suspend fun casesBefore(car: CarId, call: Instant): List<RepairCase>

    suspend fun asked(car: CarId, call: Instant, case: RepairCase)

    suspend fun answered(car: CarId, call: Instant, answer: RepairAnswer)

    suspend fun save(car: CarId, call: Instant, diagnosis: CallDiagnosis, appVersion: String?)
}
