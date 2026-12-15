package app.otto.garage

import app.otto.obd.LivePid
import kotlin.math.abs
import kotlin.time.ComparableTimeMark

class TrimRule : DriveRule {
    override val alwaysSays = false
    override val watches = FuelBank.entries.flatMap { listOf(it.shortTerm, it.longTerm) }.toSet()
    private val longAtStart = mutableMapOf<FuelBank, Double>()
    private val beyondSince = mutableMapOf<FuelBank, ComparableTimeMark>()
    private var lastSaid: ComparableTimeMark? = null

    override fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? {
        if (reading == DriveReading.NoAnswer) beyondSince.clear()
        if (reading !is DriveReading.Live) return null
        val swing = FuelBank.entries.mapNotNull { bank -> swingOn(bank, reading.values, at) }.firstOrNull()
        if (swing == null || !mayAlert || resting(at)) return null
        lastSaid = at
        return swing
    }

    private fun swingOn(bank: FuelBank, values: Map<LivePid, Double>, at: ComparableTimeMark): DriveAlert? {
        val long = values[bank.longTerm]
        val total = values[bank.shortTerm]?.let { short -> long?.let { short + it } }
        if (total == null || abs(total) <= DriveLimits.TRIM_TOTAL_BEYOND_PERCENT) beyondSince.remove(bank) else beyondSince.getOrPut(bank) { at }
        if (long == null) return null
        val start = longAtStart.getOrPut(bank) { long }
        val since = beyondSince[bank]
        return when {
            abs(long - start) > DriveLimits.LONG_TRIM_MOVE_POINTS -> DriveAlert.LongTrimMoved(bank, start, long)
            total != null && since != null && at - since >= DriveLimits.TRIM_TOTAL_FOR -> DriveAlert.TrimTotalBeyond(bank, total)
            else -> null
        }
    }

    private fun resting(at: ComparableTimeMark): Boolean = lastSaid?.let { at - it < DriveLimits.TRIM_AGAIN_AFTER } ?: false
}
