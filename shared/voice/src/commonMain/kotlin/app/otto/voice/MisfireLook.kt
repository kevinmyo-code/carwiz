package app.otto.voice

import app.otto.model.IgnitionCoils
import app.otto.model.MisfireSpot

data class MisfireLook(val code: String, val heading: String, val sketch: Sketch, val sketchSaid: String, val caption: String, val steps: List<MisfireStep>) {
    companion object {
        fun of(map: MisfireMap): MisfireLook = MisfireLook(map.code, heading(map.spot), MisfireSketch.of(map), sketchSaid(map), caption(map), steps(map))

        private fun heading(spot: MisfireSpot): String = when (spot) {
            is MisfireSpot.One -> if (spot.cameBack) "Cylinder ${spot.cylinder} is misfiring again" else "Cylinder ${spot.cylinder} is misfiring"
            is MisfireSpot.Moved -> "The misfire moved from ${spot.from} to ${spot.to}"
            is MisfireSpot.Several -> "Cylinders ${listed(spot.now)} are misfiring"
        }

        private fun sketchSaid(map: MisfireMap): String {
            val counts = map.counts?.byCylinder?.entries?.sortedBy { it.key }?.joinToString { "cylinder ${it.key}, ${it.value}" }
            val view = if (map.engine is MisfireEngine.Known) "Top view of the engine" else "The cylinders in a row"
            return listOfNotNull("$view. ${heading(map.spot)}.", counts?.let { "${span(map.counts)}: $it." }).joinToString(" ")
        }

        private fun caption(map: MisfireMap): String = listOfNotNull(
            map.counts?.let { "${span(it)}." },
            when (map.engine) {
                is MisfireEngine.Known -> "Cylinder 1 is at the belt end."
                is MisfireEngine.Unmapped -> "Numbered in order, not a map of your engine."
            },
        ).joinToString(" ")

        private fun span(count: MisfireCount): String = when (count.span) {
            CountSpan.ThisDrive -> "Misfires this drive"
            CountSpan.LastTenDrives -> "Average misfires over the last ten drives"
        }

        private fun steps(map: MisfireMap): List<MisfireStep> = when (val spot = map.spot) {
            is MisfireSpot.One -> oneCylinder(map, spot)
            is MisfireSpot.Moved -> listOf(
                if (map.coilsShared) {
                    MisfireStep(null, "Check the spark plug on ${spot.to}", "The cylinders share ignition coils here, so a coil swap cannot explain the move.")
                } else {
                    MisfireStep(null, "If you swapped those coils, the coil is bad", "Replace the coil that is now on cylinder ${spot.to}.")
                },
            )
            is MisfireSpot.Several -> listOf(
                MisfireStep(null, "More than one cylinder, so one bad coil is less likely", "Check the spark plugs first, then look for a vacuum leak or low fuel pressure."),
            )
        }

        private fun oneCylinder(map: MisfireMap, spot: MisfireSpot.One): List<MisfireStep> {
            val swap = map.swap
            return when {
                swap != null && spot.cameBack -> listOf(
                    MisfireStep(null, "Already swapped the coils on ${pair(swap)}?", "Then the coil is not the cause. Check the spark plug on ${spot.cylinder} next."),
                    MisfireStep(null, "Not yet?", "Swap them with the engine off and cool, clear the code, drive, and scan again."),
                )
                swap != null -> listOf(
                    MisfireStep(1, "Swap the coils on ${pair(swap)}", "Engine off and cool."),
                    CLEAR_AND_DRIVE,
                    MisfireStep(3, "Scan again", "Moved to ${swap.second}? The coil is bad. Still on ${swap.first}? Check the spark plug next."),
                )
                map.coilsShared -> listOf(
                    MisfireStep(1, "Check the spark plug on ${spot.cylinder}", "The cylinders share ignition coils here, so there is no coil to swap."),
                    CLEAR_AND_DRIVE,
                    MisfireStep(3, "Scan again", "Still on ${spot.cylinder}? Check the spark there, then the injector."),
                )
                else -> listOf(
                    MisfireStep(null, "If each cylinder has its own coil, swap ${spot.cylinder} with a neighbor", "Then clear the code, drive, and scan again."),
                )
            }
        }

        private val CLEAR_AND_DRIVE = MisfireStep(2, "Clear the code, then drive", "Ask me to clear it.")
    }
}

data class MisfireStep(val number: Int?, val title: String, val detail: String)

internal val MisfireMap.coilsShared: Boolean get() = (engine as? MisfireEngine.Known)?.engine?.plan?.coils == IgnitionCoils.Shared

internal fun pair(cylinders: Pair<Int, Int>): String = "${cylinders.first} and ${cylinders.second}"

internal fun listed(cylinders: List<Int>): String =
    if (cylinders.size == 1) cylinders.single().toString() else "${cylinders.dropLast(1).joinToString()} and ${cylinders.last()}"
