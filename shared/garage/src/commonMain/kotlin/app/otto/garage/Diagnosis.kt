package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.obd.DtcCode
import kotlin.time.Instant

data class Fix(val entry: ServiceEntry, val kind: RepairKind) {
    val at: Instant get() = entry.done.roughly
}

sealed interface DiagnosisState {
    data object Open : DiagnosisState

    sealed interface Linked : DiagnosisState {
        val fix: Fix
    }

    data class Fixed(override val fix: Fix) : Linked

    sealed interface Judged : Linked {
        val at: Instant
        val copy: OutcomeCopy
        val result: FixResult
    }

    data class Confirmed(override val fix: Fix, override val at: Instant, override val copy: OutcomeCopy = OutcomeCopy.Undecided) : Judged {
        override val result: FixResult get() = FixResult.Confirmed
    }

    data class Failed(
        override val fix: Fix,
        override val at: Instant,
        val codesBack: Set<DtcCode>,
        override val copy: OutcomeCopy = OutcomeCopy.Undecided,
    ) : Judged {
        override val result: FixResult get() = FixResult.Failed
    }
}

sealed interface OutcomeCopy {
    data object Undecided : OutcomeCopy

    data class Due(val id: String) : OutcomeCopy

    data object Sent : OutcomeCopy

    data object Withheld : OutcomeCopy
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

val SavedCar.openDiagnoses: List<Diagnosis> get() = diagnoses.filter { it.state == DiagnosisState.Open }

fun Garage.diagnosed(id: CarId, call: Instant, codes: Set<DtcCode>, kinds: List<RepairKind>): Garage =
    copy(cars = cars.map { if (it.id == id) it.diagnosed(Diagnosis(call, it.odometers.current?.miles, codes, kinds, DiagnosisState.Open)) else it })

fun Garage.fixed(id: CarId, code: DtcCode, fix: Fix): Garage = copy(cars = cars.map { if (it.id == id) it.fixed(code, fix) else it })

private fun SavedCar.diagnosed(diagnosis: Diagnosis): SavedCar = copy(diagnoses = (diagnoses + diagnosis).underOwnRules())

internal fun List<Diagnosis>.underOwnRules(): List<Diagnosis> {
    val byCall = sortedBy(Diagnosis::call)
    return byCall
        .filterIndexed { at, diagnosis -> diagnosis.state != DiagnosisState.Open || byCall.drop(at + 1).none { later -> later.codes == diagnosis.codes } }
        .takeLast(Diagnosis.MOST_PER_CAR)
}

private fun SavedCar.fixed(code: DtcCode, fix: Fix): SavedCar {
    val open = openDiagnoses.lastOrNull { code in it.codes } ?: return this
    return copy(diagnoses = diagnoses.map { if (it === open) it.linked(fix) else it })
}
