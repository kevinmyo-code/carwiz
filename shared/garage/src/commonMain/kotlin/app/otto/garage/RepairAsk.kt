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

fun SavedCar.repairToAsk(now: Instant): Diagnosis? =
    diagnoses.mapNotNull { diagnosis -> diagnosis.fixToAsk(now)?.let { it to diagnosis } }.sortedBy { (fix) -> fix.at }.lastOrNull()?.second

private fun Diagnosis.fixToAsk(now: Instant): Fix? {
    val fixed = state as? DiagnosisState.Fixed ?: return null
    val age = now - fixed.fix.at
    val lastRaised = (fixed.asks + listOfNotNull(fixed.answer?.at)).maxOrNull()
    val mayAsk = !fixed.driverSaysItWorked && fixed.asks.size < RepairAsk.MOST_ASKS && (lastRaised == null || now - lastRaised >= RepairAsk.ASK_AGAIN_AFTER)
    return fixed.fix.takeIf { mayAsk && age in RepairAsk.DRIVEN_FOR..RepairAsk.STILL_FRESH }
}
