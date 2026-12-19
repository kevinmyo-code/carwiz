package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

fun interface DiagnosisBook {
    suspend fun save(car: CarId, call: Instant, diagnosis: CallDiagnosis)
}
