package app.otto.garage

private data class JudgedDiagnosis(val car: SavedCar, val diagnosis: Diagnosis, val state: DiagnosisState.Judged)

internal fun Garage.undecidedOutcomes(): Boolean = judged().any { it.state.copy == OutcomeCopy.Undecided }

internal fun Garage.dueOutcomes(): List<DiagnosisOutcome> = judged().mapNotNull { (car, diagnosis, judged) ->
    val due = judged.copy as? OutcomeCopy.Due ?: return@mapNotNull null
    DiagnosisOutcome(due.id, car.details, diagnosis.codes, diagnosis.kinds, judged.fix.kind, judged.result, (judged.at - judged.fix.at).inWholeDays)
}

internal fun Garage.decideOutcomes(send: Boolean, newId: () -> String): Garage = copyEach { copy ->
    when {
        copy != OutcomeCopy.Undecided -> copy
        send -> OutcomeCopy.Due(newId())
        else -> OutcomeCopy.Withheld
    }
}

internal fun Garage.outcomeCopied(id: String, now: OutcomeCopy): Garage = copyEach { if (it == OutcomeCopy.Due(id)) now else it }

internal fun Garage.withholdUnsentOutcomes(): Garage = copyEach { if (it is OutcomeCopy.Due || it == OutcomeCopy.Undecided) OutcomeCopy.Withheld else it }

private fun Garage.judged(): List<JudgedDiagnosis> =
    cars.flatMap { car -> car.diagnoses.mapNotNull { diagnosis -> (diagnosis.state as? DiagnosisState.Judged)?.let { JudgedDiagnosis(car, diagnosis, it) } } }

private fun Garage.copyEach(change: (OutcomeCopy) -> OutcomeCopy): Garage =
    copy(cars = cars.map { car -> car.copy(diagnoses = car.diagnoses.map { it.withCopy(change) }) })

internal fun Diagnosis.withCopy(change: (OutcomeCopy) -> OutcomeCopy): Diagnosis = when (val judged = state) {
    is DiagnosisState.Confirmed -> copy(state = judged.copy(copy = change(judged.copy)))
    is DiagnosisState.Failed -> copy(state = judged.copy(copy = change(judged.copy)))
    else -> this
}
