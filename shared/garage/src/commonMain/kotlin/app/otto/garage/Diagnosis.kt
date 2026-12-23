package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DriverAnswer
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import kotlin.time.Instant

data class Diagnosis(
    val call: Instant,
    val miles: Miles?,
    val codes: Set<DtcCode>,
    val kinds: List<RepairKind>,
    val state: DiagnosisState,
    val symptom: Symptom? = null,
    val upload: OutcomeCopy = OutcomeCopy.Undecided(),
    val evidence: CaseEvidence? = null,
    val appVersion: String? = null,
) {
    init {
        require(codes.isEmpty() == (symptom != null)) { "a diagnosis is about trouble codes or about one symptom" }
        require(kinds.isNotEmpty()) { "a diagnosis ranks at least one repair kind" }
    }

    companion object {
        const val MOST_PER_CAR = 20
    }
}

val SavedCar.openCodedDiagnoses: List<Diagnosis> get() = diagnoses.filter { it.state == DiagnosisState.Open && it.codes.isNotEmpty() }

fun Garage.diagnosed(id: CarId, call: Instant, codes: Set<DtcCode>, kinds: List<RepairKind>, symptom: Symptom? = null, appVersion: String? = null): Garage =
    changeCar(id) { it.diagnosed(Diagnosis(call, it.odometers.lastRead?.miles, codes, kinds, DiagnosisState.Open, symptom, evidence = it.evidenceAt(call, codes), appVersion = appVersion)) }

fun Garage.fixed(id: CarId, code: DtcCode, fix: Fix): Garage = changeCar(id) { it.fixed(code, fix) }

fun Garage.repairAnswered(id: CarId, diagnosedOn: Instant, kind: RepairKind, answer: DriverAnswer): Garage =
    changeDiagnosis(id, diagnosedOn) { car, case -> case.answered(kind, answer, car.scans) }

fun Garage.repairAsked(id: CarId, diagnosedOn: Instant, at: Instant): Garage = changeDiagnosis(id, diagnosedOn) { _, case -> case.asked(at) }

private fun Garage.changeDiagnosis(id: CarId, diagnosedOn: Instant, change: (SavedCar, Diagnosis) -> Diagnosis): Garage =
    changeCar(id) { car -> car.copy(diagnoses = car.diagnoses.map { if (it.call.savedAs(diagnosedOn)) change(car, it) else it }) }

private fun SavedCar.diagnosed(diagnosis: Diagnosis): SavedCar {
    val replaced = diagnoses.lastOrNull { it.state == DiagnosisState.Open && it.isSameCaseAs(diagnosis) }
    return copy(diagnoses = (diagnoses + diagnosis.copy(upload = replaced?.upload?.ofNextCall() ?: diagnosis.upload)).underOwnRules())
}

internal fun List<Diagnosis>.underOwnRules(): List<Diagnosis> {
    val byCall = sortedBy(Diagnosis::call)
    return byCall
        .filterIndexed { at, diagnosis -> diagnosis.state != DiagnosisState.Open || byCall.drop(at + 1).none(diagnosis::isSameCaseAs) }
        .takeLast(Diagnosis.MOST_PER_CAR)
}

private fun Diagnosis.isSameCaseAs(other: Diagnosis): Boolean = codes == other.codes && symptom == other.symptom

internal fun SavedCar.openDiagnosisOf(code: DtcCode): Diagnosis? = openCodedDiagnoses.lastOrNull { code in it.codes }

private fun SavedCar.fixed(code: DtcCode, fix: Fix): SavedCar {
    val open = openDiagnosisOf(code) ?: return this
    return copy(diagnoses = diagnoses.map { if (it === open) it.linked(fix) else it })
}
