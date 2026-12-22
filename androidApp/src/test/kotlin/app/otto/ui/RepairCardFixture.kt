package app.otto.ui

import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.Fix
import app.otto.garage.FixSource
import app.otto.garage.SavedCar
import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

fun fixedCase(kind: RepairKind, vararg codes: String, symptom: Symptom? = null): Diagnosis {
    val now = Clock.System.now()
    return Diagnosis(now - 9.days, null, codes.map { DtcCode.parse(it)!! }.toSet(), listOf(kind), DiagnosisState.Fixed(Fix(FixSource.Told(now - 3.days), kind)), symptom)
}

fun fixedCoilCar(): SavedCar = car("Daily driver", reads()).copy(diagnoses = listOf(fixedCase(RepairKind.IgnitionCoil, "P0301"))).drivenTo(84_210)
