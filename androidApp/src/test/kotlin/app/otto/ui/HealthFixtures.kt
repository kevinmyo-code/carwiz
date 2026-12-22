package app.otto.ui

import app.otto.garage.CodeClear
import app.otto.garage.ClearEnd
import app.otto.garage.Diagnosis
import app.otto.garage.DiagnosisState
import app.otto.garage.Fix
import app.otto.garage.FixProof
import app.otto.garage.FixSource
import app.otto.garage.HealthTimeline
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.healthTimeline
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

val healthNow = noon("2026-12-22")

fun noon(day: String): Instant = Instant.parse("${day}T12:00:00Z")

private val ready = Reading.Read(Readiness(checkEngineLightOn = false, 0, mapOf(Monitor.Catalyst to MonitorState.Complete)))

private val leaking = reads(pending = codes("P0456")).copy(readiness = ready)

private val lean = reads(stored = codes("P0171"), engineLight = true)

private fun on(day: String, reads: CarScan = reads().copy(readiness = ready)) = Scan(noon(day), reads)

fun repair(work: String, day: String): Fix {
    val entry = ServiceEntry(checkNotNull(ServiceWork.Described.of(work)), DoneWhen.On(LocalDate.parse(day)), null, EntrySource.App)
    return Fix(FixSource.Logged(entry), RepairKind.Other)
}

fun diagnosed(code: String, state: DiagnosisState) = Diagnosis(noon("2026-07-01"), null, setOf(checkNotNull(DtcCode.parse(code))), listOf(RepairKind.Other), state)

private fun cleared(day: String, code: String) = CodeClear(noon(day), listOf(checkNotNull(DtcCode.parse(code))), ClearEnd.Cleared, null)

val repairedCar = SavedCar(
    CarId("daily"),
    "Daily driver",
    null,
    scans = listOf(
        on("2026-03-02", reads(stored = codes("P0420"))),
        on("2026-04-01"),
        on("2026-07-02"),
        on("2026-07-14", lean),
        on("2026-07-20", lean),
        on("2026-07-26"),
        on("2026-08-16", lean),
        on("2026-08-25", lean),
        on("2026-09-06"),
        on("2026-10-20"),
        on("2026-11-10", leaking),
        on("2026-11-20", leaking),
        on("2026-11-21"),
        on("2026-12-08"),
        on("2026-12-20"),
    ),
    clears = listOf(cleared("2026-07-25", "P0171"), cleared("2026-09-05", "P0171")),
    diagnoses = listOf(
        diagnosed("P0171", DiagnosisState.Failed(repair("MAF sensor cleaned", "2026-07-25"), noon("2026-08-16"), setOf(checkNotNull(DtcCode.parse("P0171"))), FixProof.Scan)),
        diagnosed("P0171", DiagnosisState.Confirmed(repair("Intake hose replaced", "2026-09-05"), noon("2026-10-20"), FixProof.Scan)),
        diagnosed("P0456", DiagnosisState.Confirmed(repair("Gas cap replaced", "2026-11-21"), noon("2026-12-08"), FixProof.Scan)),
    ),
)

val troubledCar = SavedCar(
    CarId("wagon"),
    "Old wagon",
    null,
    scans = listOf(
        on("2026-12-08", reads(pending = codes("P0302"))),
        on("2026-12-12", reads(stored = codes("P0302", "P0420"), engineLight = true)),
        on("2026-12-18", reads(stored = codes("P0302"), pending = codes("P0171", "P0456"), engineLight = true)),
    ),
    diagnoses = listOf(diagnosed("P0302", DiagnosisState.Fixed(repair("New ignition coil", "2026-12-14")))),
)

fun SavedCar.timeline(): HealthTimeline = checkNotNull(healthTimeline(healthNow, TimeZone.UTC))
