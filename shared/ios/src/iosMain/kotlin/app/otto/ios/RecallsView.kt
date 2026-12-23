package app.otto.ios

import app.otto.cartools.RecallsShown
import app.otto.voice.ComponentReports
import app.otto.voice.RecallCampaign
import app.otto.voice.part
import kotlinx.datetime.number

sealed class RecallsView

object RecallsLoadingView : RecallsView()

class RecallsDetailsNeededView internal constructor(val missing: List<String>) : RecallsView()

class RecallsFoundView internal constructor(
    val recalls: List<RecallView>,
    val complaints: Int,
    val complaintParts: List<ComplaintPartView>,
    val readSeconds: Double,
    val stale: Boolean,
) : RecallsView()

class RecallsNotMatchedView internal constructor(val vehicle: String) : RecallsView()

object RecallsUnavailableView : RecallsView()

class RecallView internal constructor(
    val campaign: String,
    val part: String,
    val parkIt: Boolean,
    val parkOutside: Boolean,
    val defect: String,
    val risk: String,
    val remedy: String,
    val overTheAir: Boolean,
    val reportedYear: Int,
    val reportedMonth: Int,
    val reportedDay: Int,
    val filedUnder: List<String>,
)

class ComplaintPartView internal constructor(
    val part: String,
    val complaints: Int,
    val crashes: Int,
    val fires: Int,
    val injuries: Int,
    val deaths: Int,
)

internal fun recallsView(shown: RecallsShown): RecallsView = when (shown) {
    RecallsShown.Loading -> RecallsLoadingView
    is RecallsShown.DetailsNeeded -> RecallsDetailsNeededView(shown.missing.map { it.name.lowercase() })
    is RecallsShown.Shown -> with(shown.pack) {
        RecallsFoundView(
            recalls.map { recallView(it, namesModels = filedUnder.size > 1) },
            ownerReports.total,
            ownerReports.components.map(::complaintPartView),
            epochSeconds(readAt),
            stale,
        )
    }
    is RecallsShown.NotMatched -> RecallsNotMatchedView(shown.vehicle.spoken)
    is RecallsShown.Unavailable -> RecallsUnavailableView
}

private fun recallView(recall: RecallCampaign, namesModels: Boolean): RecallView = RecallView(
    recall.campaignNumber,
    recall.part,
    recall.parkIt,
    recall.parkOutside,
    recall.summary,
    recall.consequence,
    recall.remedy,
    recall.overTheAir,
    recall.reportedOn.year,
    recall.reportedOn.month.number,
    recall.reportedOn.day,
    if (namesModels) recall.filedUnder else emptyList(),
)

private fun complaintPartView(reports: ComponentReports): ComplaintPartView =
    ComplaintPartView(reports.part, reports.complaints, reports.crashes, reports.fires, reports.injuries, reports.deaths)
