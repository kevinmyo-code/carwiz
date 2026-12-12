package app.otto.garage

import app.otto.model.CriticalGap
import app.otto.model.criticalGaps
import kotlin.time.Instant

fun SavedCar.criticalGaps(now: Instant): List<CriticalGap> =
    criticalGaps((decode as? VinDecode.Decoded)?.details, odometer, now, milesNow = null)
