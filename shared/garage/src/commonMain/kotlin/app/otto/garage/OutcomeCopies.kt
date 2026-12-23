package app.otto.garage

sealed interface OutcomeCopy {
    data object KeptOnPhone : OutcomeCopy

    data class Undecided(val id: String? = null) : OutcomeCopy

    data class Due(val id: String) : OutcomeCopy

    data class Sent(val id: String) : OutcomeCopy

    data object Withheld : OutcomeCopy

    data object FromOtherPhone : OutcomeCopy
}

internal fun OutcomeCopy.changed(): OutcomeCopy = when (this) {
    OutcomeCopy.KeptOnPhone -> OutcomeCopy.Undecided()
    is OutcomeCopy.Undecided, OutcomeCopy.Withheld, OutcomeCopy.FromOtherPhone -> this
    is OutcomeCopy.Due -> OutcomeCopy.Undecided(id)
    is OutcomeCopy.Sent -> OutcomeCopy.Undecided(id)
}

internal fun OutcomeCopy.ofNextCall(): OutcomeCopy? = if (this == OutcomeCopy.FromOtherPhone) null else changed()

internal fun Garage.requeueing(edit: (Garage) -> Garage): Garage {
    val now = edit(this)
    return now.copy(cars = now.cars.map { moved -> car(moved.id)?.requeueing { moved } ?: moved })
}

internal fun SavedCar.requeueing(edit: (SavedCar) -> SavedCar): SavedCar {
    val now = edit(this)
    return now.copy(
        diagnoses = now.diagnoses.map { moved ->
            val was = diagnoses.firstOrNull { it.call.savedAs(moved.call) }
            if (was == null || was.toldIn(this) == moved.toldIn(now)) moved else moved.copy(upload = moved.upload.changed())
        },
    )
}

private fun Diagnosis.toldIn(car: SavedCar): Pair<OutcomeStage, FixGrade?> = state.outcomeStage() to grade(car.maintenance.entries)

internal fun Garage.undecidedOutcomes(): Boolean = cars.any { car -> car.diagnoses.any { it.upload is OutcomeCopy.Undecided } }

internal fun Garage.dueOutcomes(): List<DiagnosisOutcome> = cars.flatMap { car -> car.diagnoses.mapNotNull { it.dueOutcome(car) } }

internal fun Garage.undecidedWindows(): Set<DriveWindow> =
    cars.flatMap { car -> car.diagnoses.filter { it.upload is OutcomeCopy.Undecided }.flatMap { it.windowsToRead(car.id) } }.toSet()

internal fun Garage.decideOutcomes(send: Boolean, found: ReadingsFound, newId: () -> String): Garage = changeEach { car, diagnosis ->
    val copy = diagnosis.upload
    when {
        copy !is OutcomeCopy.Undecided -> diagnosis
        !send -> diagnosis.copy(upload = OutcomeCopy.Withheld)
        !found.keys.containsAll(diagnosis.windowsToRead(car.id)) -> diagnosis
        else -> diagnosis.withReadings(car.id, found).copy(upload = OutcomeCopy.Due(copy.id ?: newId()))
    }
}

internal fun Garage.outcomeCopied(sent: DiagnosisOutcome, now: OutcomeCopy): Garage =
    changeEach { car, diagnosis -> if (diagnosis.dueOutcome(car)?.copy(evidence = sent.evidence) == sent) diagnosis.copy(upload = now) else diagnosis }

internal fun Garage.withholdOutcomes(): Garage = changeEach { _, diagnosis -> diagnosis.copy(upload = OutcomeCopy.Withheld) }

private fun Diagnosis.dueOutcome(car: SavedCar): DiagnosisOutcome? =
    (upload as? OutcomeCopy.Due)?.let {
        DiagnosisOutcome(it.id, car.details, codes, symptom, kinds, state.outcomeStage(), grade(car.maintenance.entries), OutcomeEvidence.of(this), appVersion?.let { GuessOrigin(it, call) })
    }

private fun DiagnosisState.outcomeStage(): OutcomeStage = when (this) {
    DiagnosisState.Open -> OutcomeStage.Open
    is DiagnosisState.Fixed -> OutcomeStage.Fixed(fix.kind, driverSaysItWorked)
    is DiagnosisState.Judged -> OutcomeStage.Judged(fix.kind, result, proof, (at - fix.at).inWholeDays.coerceAtLeast(0))
}

private fun Garage.changeEach(change: (SavedCar, Diagnosis) -> Diagnosis): Garage =
    copy(cars = cars.map { car -> car.copy(diagnoses = car.diagnoses.map { change(car, it) }) })
