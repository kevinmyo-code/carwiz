package app.otto.cartools

import app.otto.garage.FuelBank
import app.otto.garage.frameRange
import app.otto.obd.LivePid
import app.otto.voice.GaugeMeaning

internal val FUEL_TRIMS: List<LivePid> = FuelBank.entries.flatMap { listOf(it.shortTerm, it.longTerm) }

private const val CLEARLY_OFF_ZERO_PERCENT = 5.0

internal fun LivePid.trimMeaning(percent: Double): GaugeMeaning? {
    if (this !in FUEL_TRIMS) return null
    val normal = frameRange(make = null).normalFor(readings = emptyMap(), fuel = null) ?: return null
    return when {
        percent > normal.endInclusive -> GaugeMeaning.AddingFuel
        percent < normal.start -> GaugeMeaning.CuttingFuel
        percent > CLEARLY_OFF_ZERO_PERCENT -> GaugeMeaning.NormalOnTheLeanSide
        percent < -CLEARLY_OFF_ZERO_PERCENT -> GaugeMeaning.NormalOnTheRichSide
        else -> GaugeMeaning.Normal
    }
}
