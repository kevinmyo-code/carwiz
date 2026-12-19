package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import kotlin.time.Instant

sealed interface DiagnosisState {
    data object Open : DiagnosisState
}

data class Diagnosis(val call: Instant, val miles: Miles?, val codes: Set<DtcCode>, val kinds: List<RepairKind>, val state: DiagnosisState) {
    init {
        require(codes.isNotEmpty()) { "a diagnosis names at least one trouble code" }
        require(kinds.isNotEmpty()) { "a diagnosis ranks at least one repair kind" }
    }

    companion object {
        const val MOST_PER_CAR = 20
    }
}

fun Garage.diagnosed(id: CarId, call: Instant, codes: Set<DtcCode>, kinds: List<RepairKind>): Garage =
    copy(cars = cars.map { if (it.id == id) it.diagnosed(Diagnosis(call, it.odometers.current?.miles, codes, kinds, DiagnosisState.Open)) else it })

private fun SavedCar.diagnosed(diagnosis: Diagnosis): SavedCar {
    val kept = diagnoses.filterNot { it.state == DiagnosisState.Open && it.codes == diagnosis.codes }
    return copy(diagnoses = (kept + diagnosis).takeLast(Diagnosis.MOST_PER_CAR))
}
