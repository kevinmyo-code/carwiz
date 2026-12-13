package app.otto.backend

import app.otto.voice.ComponentReports
import app.otto.voice.Evidence
import app.otto.voice.KnowledgeLookup
import app.otto.voice.KnowledgePack
import app.otto.voice.NameMatch
import app.otto.voice.OwnerReports
import app.otto.voice.RecallCampaign
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

private val matchByName = mapOf(
    "exact" to NameMatch.Exact,
    "normalized" to NameMatch.Normalized,
    "alias" to NameMatch.Alias,
    "family" to NameMatch.Family,
)

internal fun knowledgeLookup(code: Int, body: String): KnowledgeLookup = when (code) {
    200 -> readPack(body)?.let(KnowledgeLookup::Found) ?: KnowledgeLookup.Unavailable("the backend's answer could not be read")
    404 -> if (notMatched(body)) KnowledgeLookup.NotMatched else KnowledgeLookup.Unavailable("the backend answered 404 without saying the model is unknown")
    401 -> KnowledgeLookup.Unavailable("the backend did not accept this install's token")
    503 -> KnowledgeLookup.Unavailable("NHTSA did not answer and the backend has no copy")
    else -> KnowledgeLookup.Unavailable("the backend answered $code")
}

private fun notMatched(body: String): Boolean = try {
    Json.parseToJsonElement(body).jsonObject.text("matched_as") == "none"
} catch (_: IllegalArgumentException) {
    false
}

private fun readPack(body: String): KnowledgePack? = try {
    pack(Json.parseToJsonElement(body).jsonObject)
} catch (_: IllegalArgumentException) {
    null
}

private fun pack(answer: JsonObject): KnowledgePack {
    val complaints = answer.obj("complaints")
    require(complaints.text("evidence") == Evidence.OwnerReports.name) { "complaints are not owner reports" }
    return KnowledgePack(
        match = requireNotNull(matchByName[answer.text("matched_as")]) { "unknown matched_as" },
        filedUnder = answer.list("nhtsa_models").map { it.text() },
        readAt = Instant.parse(answer.text("fetched_at")),
        stale = answer.flag("stale"),
        recalls = answer.list("recalls").map { recall(it.jsonObject) },
        ownerReports = OwnerReports(complaints.count("total"), complaints.list("components").map { component(it.jsonObject) }),
    )
}

private fun recall(row: JsonObject): RecallCampaign {
    require(row.text("evidence") == Evidence.Recall.name) { "a recall is not marked Recall" }
    return RecallCampaign(
        campaignNumber = row.text("campaign_number"),
        component = row.text("component"),
        summary = row.text("summary"),
        consequence = row.text("consequence"),
        remedy = row.text("remedy"),
        reportedOn = day(row.text("reported_on")),
        parkIt = row.flag("park_it"),
        parkOutside = row.flag("park_outside"),
        overTheAir = row.flag("over_the_air"),
    )
}

private fun component(row: JsonObject) = ComponentReports(
    component = row.text("component"),
    complaints = row.count("complaints"),
    crashes = row.count("crashes"),
    fires = row.count("fires"),
    injuries = row.count("injuries"),
    deaths = row.count("deaths"),
    newestFiledOn = day(row.text("newest_filed_on")),
)

private fun day(date: String): Instant = Instant.parse("${date}T00:00:00Z")

private fun JsonObject.field(name: String): JsonElement = requireNotNull(get(name)) { "$name is missing" }

private fun JsonObject.obj(name: String): JsonObject = field(name).jsonObject

private fun JsonObject.list(name: String): List<JsonElement> = field(name).jsonArray

private fun JsonObject.text(name: String): String = field(name).text()

private fun JsonObject.count(name: String): Int = requireNotNull((field(name) as? JsonPrimitive)?.intOrNull) { "$name is not a whole number" }

private fun JsonObject.flag(name: String): Boolean = requireNotNull((field(name) as? JsonPrimitive)?.booleanOrNull) { "$name is not true or false" }

private fun JsonElement.text(): String = requireNotNull((this as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull) { "a text field is not text" }
