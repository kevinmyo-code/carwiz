package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.CarScan
import kotlin.test.assertNotNull
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal val healthNow = Instant.parse("2026-12-22T12:00:00Z")

internal fun noon(day: String): Instant = Instant.parse("${day}T12:00:00Z")

internal fun scanOn(day: String, reads: CarScan = carScan()) = Scan(noon(day), reads)

internal fun clearOn(day: String, vararg before: String, end: ClearEnd = ClearEnd.Cleared) = CodeClear(noon(day), before.map(::dtc), end, null)

internal fun healthCar(vararg scans: Scan, clears: List<CodeClear> = emptyList(), diagnoses: List<Diagnosis> = emptyList()) =
    SavedCar(CarId("car"), "Daily driver", corollaVin, scans.toList(), clears = clears, diagnoses = diagnoses)

internal fun SavedCar.timeline(zone: TimeZone = TimeZone.UTC): HealthTimeline = assertNotNull(healthTimeline(healthNow, zone))

internal fun HealthTimeline.lane(code: String): CodeLane = codes.single { it.code == dtc(code) }

internal fun HealthTimeline.spans(code: String): List<String> = lane(code).spans.map { "${it.kind} ${it.span.days()}" }

internal fun HealthSpan.days(): String = listOf(firstSeen, lastSeen).joinToString(" to ") { it.toLocalDateTime(TimeZone.UTC).date.toString() }

internal fun logged(day: String, work: String = "Gas cap replaced") =
    Fix(FixSource.Logged(ServiceEntry(ServiceWork.Described.of(work)!!, DoneWhen.On(LocalDate.parse(day)), null, EntrySource.App)), RepairKind.FuelCap)

internal fun told(day: String) = Fix(FixSource.Told(noon(day)), RepairKind.MafSensor)

internal fun said(worked: RepairWorked, day: String) = DriverAnswer(worked, noon(day), AnsweredBy.Tap)

internal fun diagnosis(state: DiagnosisState, vararg codes: String) =
    Diagnosis(noon("2026-06-01"), null, codes.map(::dtc).toSet(), listOf(RepairKind.FuelCap), state)
