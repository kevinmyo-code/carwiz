package app.otto.garage

import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.criticalGaps
import app.otto.model.notKnownDetails
import kotlin.time.Instant

fun SavedCar.criticalGaps(now: Instant): List<CriticalGap> =
    criticalGaps(details, odometers, notKnown, now)

fun SavedCar.notKnownDetails(now: Instant): List<CriticalDetail> =
    notKnownDetails(details, odometers, notKnown, now)
