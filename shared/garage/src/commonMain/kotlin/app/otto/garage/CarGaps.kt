package app.otto.garage

import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.criticalGaps
import app.otto.model.known
import app.otto.model.notKnownDetails
import kotlin.time.Instant

internal val detailsFromTheVin = setOf(CriticalDetail.Make, CriticalDetail.Model, CriticalDetail.Year, CriticalDetail.Engine, CriticalDetail.Fuel)

fun SavedCar.criticalGaps(now: Instant): List<CriticalGap> =
    criticalGaps(details, odometers, notKnown, now).filterNot { decodePending && it.detail in detailsFromTheVin }

fun SavedCar.readFirst(now: Instant): List<CriticalDetail> =
    if (vin == null && decode == null && scans.isEmpty()) criticalGaps(now).map { it.detail }.filter { it in detailsFromTheVin } else emptyList()

fun SavedCar.notKnownDetails(now: Instant): List<CriticalDetail> =
    notKnownDetails(details, odometers, notKnown, now)

val SavedCar.decodePending: Boolean
    get() = vin != null && decode == null

val SavedCar.wantsVin: Boolean
    get() = vin == null && !details.known().containsAll(detailsFromTheVin)
