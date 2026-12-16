package app.otto.voice

import app.otto.model.CarDetails

internal object KnownIssuesGlance {
    private const val LABEL = "- Recalls and owner reports"
    private const val NOT_NONE = "Do not say the car has no recalls."

    fun notLookedUp(details: CarDetails): String = "$LABEL: not looked up, because ${VehicleKey.notKnownYet(details)}."

    fun of(vehicle: VehicleKey, lookup: KnowledgeLookup?): String = when (lookup) {
        null, KnowledgeLookup.Loading -> "$LABEL for the ${vehicle.spoken}: still loading. $NOT_NONE"
        is KnowledgeLookup.Found -> found(vehicle, lookup.pack)
        KnowledgeLookup.NotMatched -> "$LABEL: NHTSA lists no ${vehicle.spoken}, so there are no records to check."
        is KnowledgeLookup.Unavailable ->
            "$LABEL for the ${vehicle.spoken}: could not be loaded yet. Call ${OttoTool.LookUpKnownIssues.toolName} to try again. $NOT_NONE"
    }

    private fun found(vehicle: VehicleKey, pack: KnowledgePack): String = listOfNotNull(
        "$LABEL for the ${vehicle.spoken}, from NHTSA: ${recalls(pack.recalls)} and ${complaints(pack.ownerReports.total)}.",
        "The records are out of date.".takeIf { pack.stale },
        "Call ${OttoTool.LookUpKnownIssues.toolName} before you name or describe any of them.",
    ).joinToString(" ")

    private fun recalls(recalls: List<RecallCampaign>): String {
        if (recalls.isEmpty()) return "no safety recalls listed for this model and year, which does not mean the car has none,"
        val parked = recalls.count { it.parkIt || it.parkOutside }
        val counted = if (recalls.size == 1) "1 safety recall" else "${recalls.size} safety recalls"
        val verb = if (parked == 1) "says" else "say"
        return if (parked == 0) counted else "$counted, $parked of them $verb to park the car until it is repaired,"
    }

    private fun complaints(total: Int): String = when (total) {
        0 -> "no owner complaints"
        1 -> "1 owner complaint"
        else -> "$total owner complaints"
    }
}
