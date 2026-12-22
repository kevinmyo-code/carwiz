package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.LivePid
import kotlin.time.Instant

data class ReadingSummary(val low: Double, val middle: Double, val high: Double, val samples: Int) {
    companion object {
        fun of(values: List<Double>): ReadingSummary? {
            if (values.isEmpty()) return null
            val sorted = values.sorted()
            val middle = (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2
            return ReadingSummary(sorted.first(), middle, sorted.last(), sorted.size)
        }
    }
}

data class DriveWindow(val car: CarId, val startedFrom: Instant, val startedBefore: Instant)

fun interface CaseReadings {
    suspend fun ofNewestDrive(window: DriveWindow): Map<LivePid, ReadingSummary>?
}

internal val SUMMARIZED: Set<LivePid> = DriveRecorder.RECORDED - LivePid.VehicleSpeed

suspend fun DriveBook.newestReadings(window: DriveWindow): Map<LivePid, ReadingSummary>? =
    newest(window.car, window.startedFrom, window.startedBefore) { drive ->
        drive.readings.filterKeys { it in SUMMARIZED }
            .mapNotNull { (pid, samples) -> ReadingSummary.of(samples.map(DriveSample::value))?.let { pid to it } }
            .toMap().takeIf { it.isNotEmpty() }
    }

internal typealias ReadingsFound = Map<DriveWindow, Map<LivePid, ReadingSummary>?>

internal fun Diagnosis.windowsToRead(car: CarId): List<DriveWindow> = listOfNotNull(
    evidence?.before?.takeIf { it.readings == null }?.window(car),
    evidence?.after?.takeIf { it.readings == null }?.windowAfterFix(car, state),
)

internal fun Diagnosis.withReadings(car: CarId, found: ReadingsFound): Diagnosis {
    val evidence = evidence ?: return this
    return copy(
        evidence = CaseEvidence(
            before = evidence.before.run { copy(readings = readings ?: found[window(car)]) },
            after = evidence.after?.run { copy(readings = readings ?: windowAfterFix(car, state)?.let(found::get)) },
        ),
    )
}

private fun CaseSnapshot.window(car: CarId) = DriveWindow(car, asOf - CaseEvidence.RECENT, asOf)

private fun CaseSnapshot.windowAfterFix(car: CarId, state: DiagnosisState): DriveWindow? =
    (state as? DiagnosisState.Linked)?.let { DriveWindow(car, it.fix.at, asOf) }
