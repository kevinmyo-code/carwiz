package app.otto.voice

import kotlin.time.Instant

data class KnowledgePack(
    val filedUnder: List<String>,
    val readAt: Instant,
    val stale: Boolean,
    val recalls: List<RecallCampaign>,
    val ownerReports: OwnerReports,
)

data class RecallCampaign(
    val campaignNumber: String,
    val component: String,
    val summary: String,
    val consequence: String,
    val remedy: String,
    val reportedOn: Instant,
    val parkIt: Boolean,
    val parkOutside: Boolean,
    val overTheAir: Boolean,
    val filedUnder: List<String>,
)

data class OwnerReports(val total: Int, val components: List<ComponentReports>)

data class ComponentReports(
    val component: String,
    val complaints: Int,
    val crashes: Int,
    val fires: Int,
    val injuries: Int,
    val deaths: Int,
    val newestFiledOn: Instant,
)
