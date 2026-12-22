package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DriverAnswer
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

object RepairAsk {
    val DRIVEN_FOR = 12.hours
    val STILL_FRESH = 60.days
    val ASK_AGAIN_AFTER = 7.days
    const val MOST_ASKS = 2
}

data class RepairTap(val diagnosis: Diagnosis, val kind: RepairKind) {
    val about: String get() = diagnosis.symptom?.said?.replaceFirstChar(Char::uppercase) ?: diagnosis.codes.map { it.value }.sorted().joinToString()
}

fun SavedCar.repairToAsk(now: Instant): Diagnosis? = newestFix(now) { it.asks.size < RepairAsk.MOST_ASKS && !it.askedLately(now) }?.diagnosis

fun SavedCar.repairToTap(now: Instant): RepairTap? = newestFix(now) { it.asks.size < RepairAsk.MOST_ASKS || it.askedLately(now) }

fun Garage.repairTapped(id: CarId, tap: RepairTap, worked: RepairWorked, at: Instant): Garage =
    repairAnswered(id, tap.diagnosis.call, tap.kind, DriverAnswer(worked, at, AnsweredBy.Tap))

private fun SavedCar.newestFix(now: Instant, mayAsk: (DiagnosisState.Fixed) -> Boolean): RepairTap? =
    diagnoses.mapNotNull { diagnosis -> (diagnosis.state as? DiagnosisState.Fixed)?.takeIf { it.unproven(now) && mayAsk(it) }?.let { diagnosis to it.fix } }
        .sortedBy { (_, fix) -> fix.at }.lastOrNull()?.let { (diagnosis, fix) -> RepairTap(diagnosis, fix.kind) }

private fun DiagnosisState.Fixed.unproven(now: Instant): Boolean =
    !driverSaysItWorked && !answeredLately(now) && now - fix.at in RepairAsk.DRIVEN_FOR..RepairAsk.STILL_FRESH

private fun DiagnosisState.Fixed.answeredLately(now: Instant): Boolean = answer?.let { now - it.at < RepairAsk.ASK_AGAIN_AFTER } ?: false

private fun DiagnosisState.Fixed.askedLately(now: Instant): Boolean = asks.maxOrNull()?.let { now - it < RepairAsk.ASK_AGAIN_AFTER } ?: false
