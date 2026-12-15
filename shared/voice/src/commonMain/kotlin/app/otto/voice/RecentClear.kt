package app.otto.voice

internal sealed interface ClearSign {
    data class ShortDistance(val kilometres: Double) : ClearSign

    data class FewWarmUps(val warmUps: Double) : ClearSign

    data class MonitorsIncomplete(val tally: MonitorTally) : ClearSign
}

internal sealed interface ClearCheck {
    data class Signs(val signs: List<ClearSign>) : ClearCheck

    data class NoSigns(val partial: Boolean) : ClearCheck

    data object NotChecked : ClearCheck
}

internal object RecentClear {
    const val KILOMETRES_UNDER = 160.0
    const val WARM_UPS_UNDER = 10.0
    const val INCOMPLETE_MONITORS_FROM = 2

    fun check(read: PrePurchaseRead): ClearCheck {
        val signs = listOfNotNull(
            read.kilometresSinceCleared.below(KILOMETRES_UNDER)?.let(ClearSign::ShortDistance),
            read.warmUpsSinceCleared.below(WARM_UPS_UNDER)?.let(ClearSign::FewWarmUps),
            read.monitors?.takeIf { it.incomplete >= INCOMPLETE_MONITORS_FROM }?.let(ClearSign::MonitorsIncomplete),
        )
        val wasRead = listOf(read.kilometresSinceCleared is Measured.Value, read.warmUpsSinceCleared is Measured.Value, read.monitors != null)
        return when {
            signs.isNotEmpty() -> ClearCheck.Signs(signs)
            wasRead.none { it } -> ClearCheck.NotChecked
            else -> ClearCheck.NoSigns(partial = !wasRead.all { it })
        }
    }

    private fun Measured.below(limit: Double): Double? = (this as? Measured.Value)?.value?.takeIf { it < limit }
}
