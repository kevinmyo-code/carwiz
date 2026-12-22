package app.otto.garage

import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

object RepairAsk {
    val DRIVEN_FOR = 12.hours
    val STILL_FRESH = 60.days
    val ASK_AGAIN_AFTER = 7.days
    const val MOST_ASKS = 2
}

fun SavedCar.repairToAsk(now: Instant): Diagnosis? = newestFix(now) { it.asks.size < RepairAsk.MOST_ASKS && !it.askedLately(now) }

fun SavedCar.repairToTap(now: Instant): Diagnosis? = newestFix(now) { it.asks.size < RepairAsk.MOST_ASKS || it.askedLately(now) }

private fun SavedCar.newestFix(now: Instant, mayAsk: (DiagnosisState.Fixed) -> Boolean): Diagnosis? =
    diagnoses.mapNotNull { diagnosis -> (diagnosis.state as? DiagnosisState.Fixed)?.takeIf { it.unproven(now) && mayAsk(it) }?.let { it.fix.at to diagnosis } }
        .sortedBy { (at) -> at }.lastOrNull()?.second

private fun DiagnosisState.Fixed.unproven(now: Instant): Boolean =
    !driverSaysItWorked && !answeredLately(now) && now - fix.at in RepairAsk.DRIVEN_FOR..RepairAsk.STILL_FRESH

private fun DiagnosisState.Fixed.answeredLately(now: Instant): Boolean = answer?.let { now - it.at < RepairAsk.ASK_AGAIN_AFTER } ?: false

private fun DiagnosisState.Fixed.askedLately(now: Instant): Boolean = asks.maxOrNull()?.let { now - it < RepairAsk.ASK_AGAIN_AFTER } ?: false
