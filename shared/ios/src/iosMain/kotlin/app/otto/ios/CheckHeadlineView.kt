package app.otto.ios

import app.otto.model.Units
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.check.CheckHeadline
import app.otto.voice.check.SinceClear
import kotlin.math.roundToInt

sealed class CheckHeadlineView

object VinsDifferHeadlineView : CheckHeadlineView()

class PermanentCodesHeadlineView internal constructor(val codes: String) : CheckHeadlineView()

object JustClearedHeadlineView : CheckHeadlineView()

class ClearedDistanceHeadlineView internal constructor(val distance: Int, val symbol: String) : CheckHeadlineView()

class ClearedDrivesHeadlineView internal constructor(val drives: Int) : CheckHeadlineView()

class ActiveCodesHeadlineView internal constructor(val count: Int, val buying: Boolean) : CheckHeadlineView()

class PendingCodesHeadlineView internal constructor(val count: Int) : CheckHeadlineView()

object CodesNotReadHeadlineView : CheckHeadlineView()

class VinUnknownHeadlineView internal constructor(val typed: Boolean) : CheckHeadlineView()

object LookupFailedHeadlineView : CheckHeadlineView()

class RecallsHeadlineView internal constructor(val recalls: Int, val cars: String) : CheckHeadlineView()

class StillLookingHeadlineView internal constructor(val car: String) : CheckHeadlineView()

class NothingFoundHeadlineView internal constructor(val soFar: String) : CheckHeadlineView()

internal fun checkHeadlineView(headline: CheckHeadline, guest: GuestCar, units: Units): CheckHeadlineView {
    val buying = guest.reason == GuestReason.Buying
    return when (headline) {
        is CheckHeadline.VinsDiffer -> VinsDifferHeadlineView
        is CheckHeadline.PermanentCodes -> PermanentCodesHeadlineView(headline.codes.joinToString { it.code })
        is CheckHeadline.ClearedRecently -> clearedView(headline.since, units)
        is CheckHeadline.ActiveCodes -> if (headline.isAlarm) ActiveCodesHeadlineView(headline.codes.size, buying) else PendingCodesHeadlineView(headline.codes.size)
        CheckHeadline.CodesNotRead -> CodesNotReadHeadlineView
        CheckHeadline.VinUnknown -> VinUnknownHeadlineView(typed = guest.given != null)
        is CheckHeadline.LookupFailed -> LookupFailedHeadlineView
        is CheckHeadline.RecallsToCheck -> RecallsHeadlineView(headline.recalls, headline.vehicle.several)
        CheckHeadline.StillLooking -> StillLookingHeadlineView(guest.spoken.orEmpty())
        is CheckHeadline.NothingFound -> NothingFoundHeadlineView(soFar(headline, buying))
    }
}

private fun clearedView(since: SinceClear, units: Units): CheckHeadlineView = when (since) {
    is SinceClear.Driven -> units.distance.fromKilometres(since.kilometres).roundToInt().let { if (it == 0) JustClearedHeadlineView else ClearedDistanceHeadlineView(it, units.distance.symbol) }
    is SinceClear.WarmedUp -> if (since.times == 0) JustClearedHeadlineView else ClearedDrivesHeadlineView(since.times)
    SinceClear.NotRead -> error("codes with no read clear distance were called recently cleared")
}

private fun soFar(headline: CheckHeadline.NothingFound, buying: Boolean): String = when {
    headline.carRead && headline.complete -> if (buying) "ReadBuying" else "ReadHelping"
    headline.carRead -> "PartlyRead"
    headline.complete -> "VinOnly"
    else -> "PartlyVin"
}
