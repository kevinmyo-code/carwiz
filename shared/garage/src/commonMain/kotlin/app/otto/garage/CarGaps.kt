package app.otto.garage

import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.criticalGaps
import app.otto.model.notKnownDetails
import kotlin.time.Instant

private val fromTheVin = setOf(CriticalDetail.Make, CriticalDetail.Model, CriticalDetail.Year, CriticalDetail.Engine, CriticalDetail.Fuel)

fun SavedCar.criticalGaps(now: Instant): List<CriticalGap> =
    criticalGaps(details, odometers, notKnown, now).filterNot { waitingForDecode() && it.detail in fromTheVin }

fun SavedCar.notKnownDetails(now: Instant): List<CriticalDetail> =
    notKnownDetails(details, odometers, notKnown, now)

private fun SavedCar.waitingForDecode(): Boolean = vin != null && decode == null
