package app.otto.cartools

import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.SavedGarage
import app.otto.garage.diagnosed
import app.otto.garage.repairAnswered
import app.otto.garage.repairAsked
import app.otto.garage.repairToAsk
import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DriverAnswer
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import app.otto.voice.CallDiagnosis
import app.otto.voice.DiagnosisBook
import app.otto.voice.RepairAnswer
import app.otto.voice.RepairCase
import kotlin.time.Instant

class GarageDiagnosisBook(private val garage: SavedGarage) : DiagnosisBook {
    override suspend fun casesBefore(car: CarId, call: Instant): List<RepairCase> {
        val saved = garage.load().car(car) ?: return emptyList()
        val toAsk = saved.repairToAsk(call)
        return saved.diagnoses.filter { it.call < call && it.state !is DiagnosisState.Judged }
            .map { RepairCase(it.call, callDiagnosis(it), it.repair, toAsk = it === toAsk) }
    }

    override suspend fun asked(car: CarId, call: Instant, case: RepairCase) = garage.update { it.repairAsked(car, case.diagnosedOn, call) }

    override suspend fun answered(car: CarId, call: Instant, answer: RepairAnswer) =
        garage.update { it.repairAnswered(car, answer.case.diagnosedOn, answer.kind, DriverAnswer(answer.worked, call, AnsweredBy.Voice)) }

    override suspend fun save(car: CarId, call: Instant, diagnosis: CallDiagnosis, appVersion: String?) {
        val codes = diagnosis.codes.map { checkNotNull(DtcCode.parse(it)) { "$it is not a trouble code" } }.toSet()
        garage.update { it.diagnosed(car, call, codes, diagnosis.kinds, diagnosis.symptom, appVersion) }
    }
}

internal val Diagnosis.repair: RepairKind? get() = (state as? DiagnosisState.Linked)?.fix?.kind

internal fun callDiagnosis(diagnosis: Diagnosis): CallDiagnosis =
    CallDiagnosis(diagnosis.codes.map { it.value }.sorted(), diagnosis.kinds.take(CallDiagnosis.MOST_KINDS), diagnosis.symptom)
