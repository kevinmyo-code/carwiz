package app.otto.voice.check

import app.otto.voice.ClearCheck
import app.otto.voice.ClearSign
import app.otto.voice.GuestScan
import app.otto.voice.Measured
import app.otto.voice.PrePurchaseRead
import app.otto.voice.RecentClear

sealed interface SinceClear {
    data object NotRead : SinceClear

    data class Driven(val kilometres: Double, val atLeast: Boolean) : SinceClear

    data class WarmedUp(val times: Int, val atLeast: Boolean) : SinceClear
}

val GuestScan.sinceClear: SinceClear? get() = prePurchase?.let(::sinceClear)

private fun sinceClear(read: PrePurchaseRead): SinceClear {
    val driven = read.kilometresSinceCleared
    val warmUps = read.warmUpsSinceCleared
    return when {
        driven is Measured.Value -> SinceClear.Driven(driven.value, driven.atLeast)
        warmUps is Measured.Value -> SinceClear.WarmedUp(warmUps.value.toInt(), warmUps.atLeast)
        else -> SinceClear.NotRead
    }
}

internal fun recentClear(read: PrePurchaseRead): SinceClear? = (RecentClear.check(read) as? ClearCheck.Signs)?.signs?.first()?.let { sign ->
    when (sign) {
        is ClearSign.ShortDistance -> SinceClear.Driven(sign.kilometres, atLeast = false)
        is ClearSign.FewWarmUps -> SinceClear.WarmedUp(sign.warmUps.toInt(), atLeast = false)
    }
}
