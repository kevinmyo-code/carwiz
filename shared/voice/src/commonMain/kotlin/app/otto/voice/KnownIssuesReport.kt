package app.otto.voice

import app.otto.model.CarDetails
import kotlinx.datetime.TimeZone

internal object KnownIssuesReport {
    const val MOST_RECALLS = 10
    const val MOST_COMPONENTS = 5
    private const val SOURCE = "NHTSA, the US safety agency"
    private const val NOT_NONE = "This does not mean the car has no recalls."
    private const val SAY_LOADING = "say you are still checking them"
    private const val SAY_UNAVAILABLE = "say you cannot check them right now"

    private val RECALL_RULE =
        "A ${Evidence.Recall} is a safety recall that the maker filed with the US safety agency. Name only the recalls the " +
            "records list, never one from memory. State it plainly, say what part it covers and what the fix is, and say " +
            "that a dealer does the recall repair for free. Say that not every car of that model is included, so the user " +
            "should check their VIN on the NHTSA recall site or with a dealer. Give the campaign number only if they ask. " +
            "With several recalls, lead with the most serious one: first one that says not to drive the car or to park it " +
            "outside, then one that risks a crash, a fire, or an injury. Then say how many more there are and offer to go " +
            "through them, rather than reading them all out at once. When a recall says not to drive the car or to park it " +
            "outside, say that before anything else about it."

    private val OWNER_REPORTS_RULE =
        "${Evidence.OwnerReports} are complaints that owners filed with the US safety agency, and nobody has verified " +
            "them. Say them as what owners commonly report for this model, with the count, in words like \"owners have " +
            "filed 40 complaints about the brakes on this model\", and never as a diagnosis of the user's car."

    private val HOW_TO_SAY = "How to say these: $RECALL_RULE $OWNER_REPORTS_RULE"

    fun of(vehicle: VehicleKey, lookup: KnowledgeLookup, zone: TimeZone): String = when (lookup) {
        is KnowledgeLookup.Found -> found(vehicle, lookup.pack, zone)
        KnowledgeLookup.NotMatched ->
            "No match: $SOURCE, lists no ${vehicle.spoken}, so there are no records to check. $NOT_NONE NHTSA may name the " +
                "model differently, or the car may not be sold in the US. Check the make, model, and year with the user, and " +
                "answer only from ${Evidence.GeneralKnowledge}."
        KnowledgeLookup.Loading ->
            "Still loading: the records for the ${vehicle.spoken} are not here yet. $NOT_NONE For now, $SAY_LOADING, and call " +
                "this again in a moment."
        is KnowledgeLookup.Unavailable ->
            "Not available: the recall and complaint records for the ${vehicle.spoken} could not be loaded just now " +
                "(${lookup.reason}). $NOT_NONE Call this again in a moment to try again. If it still fails, $SAY_UNAVAILABLE, " +
                "and suggest checking the VIN on the NHTSA recall site or with a dealer."
    }

    fun notLookedUp(details: CarDetails): String =
        "Not looked up: ${VehicleKey.notKnownYet(details)}. Ask for it, save it with ${OttoTool.SaveCarDetails.toolName}, " +
            "then call this again."

    private fun found(vehicle: VehicleKey, pack: KnowledgePack, zone: TimeZone): String = listOfNotNull(
        "Records for the ${vehicle.spoken} from $SOURCE, read on ${CalendarDay.onPhone(pack.readAt, zone)}.",
        HOW_TO_SAY,
        matchNote(pack),
        "These records are out of date: NHTSA did not answer the last refresh, so a newer recall may be missing. Say when they were read.".takeIf { pack.stale },
        recalls(pack.recalls, nameModels = pack.filedUnder.size > 1),
        ownerReports(pack.ownerReports),
    ).joinToString("\n")

    private fun matchNote(pack: KnowledgePack): String? =
        (
            "NHTSA files this car under several model names (${pack.filedUnder.joinToString()}). Each recall says which of them " +
                "it was filed under, and one filed only under another name may be for a related model rather than the user's " +
                "exact car. The owner reports count all of these names."
            ).takeIf { pack.filedUnder.size > 1 }

    private fun recalls(recalls: List<RecallCampaign>, nameModels: Boolean): String {
        if (recalls.isEmpty()) {
            return "${Evidence.Recall}: NHTSA lists no recalls for this model and year. $NOT_NONE Never give this as good news. Say " +
                "that NHTSA lists none for this model and year, and that a dealer can check the VIN to know for sure."
        }
        val older = recalls.size - MOST_RECALLS
        val order = if (recalls.any(::parkFirst)) "those the maker says to park first, then newest first" else "newest first"
        return (
            listOf("${Evidence.Recall}: ${counted(recalls.size, "safety recall", "safety recalls")} for this model and year, $order.") +
                recalls.sortedByDescending(::parkFirst).take(MOST_RECALLS).map { recall(it, nameModels) } +
                listOfNotNull("And $older older recalls not listed here.".takeIf { older > 0 })
            ).joinToString("\n")
    }

    private fun parkFirst(recall: RecallCampaign): Boolean = recall.parkIt || recall.parkOutside

    private fun recall(recall: RecallCampaign, nameModels: Boolean): String = with(recall) {
        listOfNotNull(
            "- Campaign $campaignNumber, reported $reportedOn, ${plainComponent(component)}.",
            "Filed under ${filedUnder.joinToString(" and ")}.".takeIf { nameModels },
            "The maker says not to drive the car until it is repaired.".takeIf { parkIt },
            "The maker says to park it outside, away from buildings, until it is repaired.".takeIf { parkOutside },
            "Defect: $summary",
            "Risk: $consequence",
            "Remedy: $remedy",
            "The remedy is an over-the-air software update.".takeIf { overTheAir },
        ).joinToString(" ")
    }

    private fun ownerReports(reports: OwnerReports): String {
        if (reports.total == 0) return "${Evidence.OwnerReports}: owners filed no complaints with NHTSA for this model and year."
        val top = reports.components.take(MOST_COMPONENTS).joinToString("; ", transform = ::component)
        return "${Evidence.OwnerReports}: owners filed ${reports.total} complaints with NHTSA for this model and year. They are " +
            "not verified and not a diagnosis of the user's car, and one complaint can name several parts. Most commonly " +
            "reported: $top."
    }

    private fun component(reports: ComponentReports): String = with(reports) {
        val harm = listOf(Triple(crashes, "crash", "crashes"), Triple(fires, "fire", "fires"), Triple(injuries, "injury", "injuries"), Triple(deaths, "death", "deaths"))
            .filter { (count) -> count > 0 }
            .joinToString("") { (count, one, many) -> ", ${counted(count, one, many)}" }
        "${plainComponent(component)}, ${counted(complaints, "complaint", "complaints")}, newest filed $newestFiledOn$harm"
    }

    private fun counted(count: Int, one: String, many: String): String = if (count == 1) "1 $one" else "$count $many"
}

internal fun plainComponent(component: String): String = component.lowercase().replace(":", ", ")
