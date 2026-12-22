package app.otto.garage.playbook

import app.otto.obd.CylinderMisfires

data class MisfireTally(val byCylinder: Map<Int, Int>) {
    val misfiring: List<Int>
        get() {
            val total = byCylinder.values.sum()
            return byCylinder.filterValues { total > 0 && it >= MISFIRING_SHARE * total }.keys.sorted()
        }

    companion object {
        fun thisDrive(counts: MisfireCounts): MisfireTally? = tally(counts) { it.thisDrive }

        fun lastTenDrives(counts: MisfireCounts): MisfireTally? = tally(counts) { it.lastTenAverage }

        private fun tally(counts: MisfireCounts, count: (CylinderMisfires) -> Int?): MisfireTally? =
            (counts as? MisfireCounts.Reported)?.cylinders
                ?.mapNotNull { cylinder -> count(cylinder)?.let { cylinder.cylinder to it } }
                ?.toMap()
                ?.takeIf { it.values.sum() > 0 }
                ?.let(::MisfireTally)
    }
}

private const val MISFIRING_SHARE = 0.2
