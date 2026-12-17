package app.otto.garage.playbook

import app.otto.obd.CylinderMisfires

private const val MISFIRING_SHARE = 0.2

enum class MisfireFinding(override val said: String) : Finding {
    OneCylinder(
        "the car's own misfire counts sit on one cylinder, so that cylinder's spark plug, ignition coil or injector is most likely. " +
            "To tell which, swap that cylinder's coil with a neighbour's, clear the codes, and drive: if the misfire moves with the " +
            "coil, replace the coil. If it stays, check the plug, then the injector, then have a compression test done.",
    ),
    SeveralLean(
        "the car's own misfire counts show more than one cylinder, and the fuel trims run lean at idle: a vacuum leak, a dirty MAF " +
            "sensor, or weak fuel delivery is more likely than one bad coil. Find the lean cause first.",
    ),
    Several(
        "the car's own misfire counts show more than one cylinder, with normal fuel trims at idle: worn spark plugs or ignition " +
            "parts across cylinders are most likely. Check the plugs and coils; if they are fine, have a compression test done.",
    ),
    NoneCounted(
        "the car counts no misfires this drive or over its last ten drives. The misfire may come only under load, when cold, or now " +
            "and then. Some cars update the count only at the end of a drive or stop counting once the code is set, so this does " +
            "not clear the engine.",
    ),
    NotCountedLean(
        "the app could not read misfire counts per cylinder from this car, but the fuel trims run lean at idle: a vacuum leak, a " +
            "dirty MAF sensor, or weak fuel delivery can cause the misfire. Find the lean cause first.",
    ),
    NotCounted(
        "the app could not read misfire counts per cylinder from this car, and the fuel trims are normal at idle: start with the " +
            "spark plugs and ignition coils. For a code that names one cylinder, swap its coil with a neighbour's to see if the " +
            "misfire moves.",
    ),
}

internal class MisfireRead(private val counts: MisfireCounts, val lean: Boolean) {
    private val cylinders: List<CylinderMisfires> = (counts as? MisfireCounts.Reported)?.cylinders.orEmpty()

    private val thisDriveTotal = cylinders.sumOf { it.thisDrive ?: 0 }

    private fun count(cylinder: CylinderMisfires): Int = (if (thisDriveTotal > 0) cylinder.thisDrive else cylinder.lastTenAverage) ?: 0

    val misfiring: List<Int>?
        get() {
            if (counts !is MisfireCounts.Reported) return null
            val total = cylinders.sumOf(::count)
            return cylinders.filter { total > 0 && count(it) >= MISFIRING_SHARE * total }.map { it.cylinder }
        }

    fun countMeasures(): List<Measure> = cylinders.filter { (it.thisDrive ?: 0) > 0 || (it.lastTenAverage ?: 0) > 0 }.flatMap { cylinder ->
        listOfNotNull(
            cylinder.thisDrive?.let { Measure("misfires this drive, cylinder ${cylinder.cylinder}", it.toDouble(), null) },
            cylinder.lastTenAverage?.let { Measure("average misfires over the last ten drives, cylinder ${cylinder.cylinder}", it.toDouble(), null) },
        )
    }
}

private class MisfireRow(val finding: MisfireFinding, val matches: (MisfireRead) -> Boolean)

private val MISFIRE_TABLE = listOf(
    MisfireRow(MisfireFinding.NotCountedLean) { it.misfiring == null && it.lean },
    MisfireRow(MisfireFinding.NotCounted) { it.misfiring == null },
    MisfireRow(MisfireFinding.NoneCounted) { it.misfiring?.isEmpty() == true },
    MisfireRow(MisfireFinding.OneCylinder) { it.misfiring?.size == 1 },
    MisfireRow(MisfireFinding.SeveralLean) { it.lean },
    MisfireRow(MisfireFinding.Several) { true },
)

internal fun misfireFinding(read: MisfireRead): MisfireFinding = MISFIRE_TABLE.first { it.matches(read) }.finding
