package app.otto.voice

val RecallCampaign.parkFirst: Boolean get() = parkIt || parkOutside

fun List<RecallCampaign>.mostUrgentFirst(): List<RecallCampaign> =
    sortedWith(compareByDescending<RecallCampaign> { it.parkFirst }.thenByDescending { it.reportedOn })

val RecallCampaign.part: String get() = partNamed(component)

val ComponentReports.part: String get() = partNamed(component)

private fun partNamed(component: String): String = KnownIssuesReport.plain(component).replaceFirstChar(Char::uppercaseChar)
