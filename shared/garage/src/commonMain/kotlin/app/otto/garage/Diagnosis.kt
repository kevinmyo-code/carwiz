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

fun Garage.diagnosed(id: CarId, call: Instant, codes: Set<DtcCode>, kinds: List<RepairKind>, symptom: Symptom? = null): Garage =
    changeCar(id) { it.diagnosed(Diagnosis(call, it.odometers.current?.miles, codes, kinds, DiagnosisState.Open, symptom, evidence = it.evidenceAt(call, codes))) }

fun Garage.fixed(id: CarId, code: DtcCode, fix: Fix): Garage = changeCar(id) { car -> car.requeueing { it.fixed(code, fix) } }

fun Garage.repairAnswered(id: CarId, diagnosedOn: Instant, kind: RepairKind, answer: DriverAnswer): Garage =
    changeDiagnosis(id, diagnosedOn) { car, case -> case.answered(kind, answer, car.scans) }

fun Garage.repairAsked(id: CarId, diagnosedOn: Instant, at: Instant): Garage = changeDiagnosis(id, diagnosedOn) { _, case -> case.asked(at) }

private fun Garage.changeCar(id: CarId, change: (SavedCar) -> SavedCar): Garage = copy(cars = cars.map { if (it.id == id) change(it) else it })

private fun Garage.changeDiagnosis(id: CarId, diagnosedOn: Instant, change: (SavedCar, Diagnosis) -> Diagnosis): Garage =
    changeCar(id) { car -> car.requeueing { it.copy(diagnoses = it.diagnoses.map { case -> if (case.call == diagnosedOn) change(it, case) else case }) } }

private fun SavedCar.diagnosed(diagnosis: Diagnosis): SavedCar {
    val (replaced, kept) = diagnoses.partition { it.state == DiagnosisState.Open && it.codes == diagnosis.codes && it.symptom == diagnosis.symptom }
    val sameCase = replaced.lastOrNull()?.let { diagnosis.copy(upload = it.upload.changed()) } ?: diagnosis
    return copy(diagnoses = (kept + sameCase).takeLast(Diagnosis.MOST_PER_CAR))
}

private fun SavedCar.fixed(code: DtcCode, fix: Fix): SavedCar {
    val open = openCodedDiagnoses.lastOrNull { code in it.codes } ?: return this
    return copy(diagnoses = diagnoses.map { if (it === open) it.linked(fix) else it })
}
