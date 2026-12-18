package app.otto.gemini

import app.otto.model.UserName
import app.otto.voice.Distilled
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryId
import app.otto.voice.MemoryKind
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairBudget
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

object GeminiDistilAnswer {
    private const val LEARN = "learn"
    private const val REPLACE = "replace"
    private const val MENTIONED = "mentioned"
    private const val RESOLVE = "resolve"
    const val USER_NAME = "user_name"
    const val NAME_DECLINED = "name_declined"
    const val PROFILE = "profile"
    const val SHOP_NAME = "name"
    const val SHOP_PLACE = "place"

    val ACTIONS = listOf(LEARN, REPLACE, MENTIONED, RESOLVE)
    val KINDS = MemoryKind.entries.map { it.wire }

    fun of(text: String): Distilled.Changes? {
        val answer = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (unreadable: SerializationException) {
            null
        } ?: return null
        val note = answer.text("note").orEmpty()
        val changes = (answer["changes"] as? JsonArray ?: return null).map { (it as? JsonObject)?.let(::change) ?: return null }
        val profile = when (val fields = answer[PROFILE]) {
            null, JsonNull -> emptyList()
            is JsonObject -> fields.mapNotNull { (slot, value) -> if (value == JsonNull) null else answer(slot, value) ?: return null }
            else -> return null
        }
        return Distilled.Changes(note, changes, name(answer), profile)
    }

    private fun answer(slot: String, value: JsonElement): ProfileAnswer? = when (ProfileSlot.entries.firstOrNull { it.wire == slot }) {
        null -> null
        ProfileSlot.RepairBudget -> budget(value)
        ProfileSlot.PreferredShop -> shop(value)
        ProfileSlot.HandsOn, ProfileSlot.Tools, ProfileSlot.AnswerStyle, ProfileSlot.FixPreference -> choice(slot, value)
    }

    private fun budget(value: JsonElement): RepairBudget? =
        (value as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull?.takeIf { it > 0 }?.let(::RepairBudget)

    private fun shop(value: JsonElement): PreferredShop? {
        val fields = value as? JsonObject ?: return null
        val name = fields.text(SHOP_NAME)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return PreferredShop(name, fields.text(SHOP_PLACE)?.trim()?.takeIf { it.isNotEmpty() })
    }

    private fun choice(slot: String, value: JsonElement): ProfileChoice? =
        (value as? JsonPrimitive)?.takeIf { it.isString }?.let { ProfileChoice.of(slot, it.content) }

    private fun name(answer: JsonObject): UserName? = when {
        (answer[NAME_DECLINED] as? JsonPrimitive)?.booleanOrNull == true -> UserName.Declined
        else -> answer.text(USER_NAME)?.let(UserName::heard)
    }

    private fun change(change: JsonObject): MemoryChange? {
        val id = change.text("id")?.let(::MemoryId)
        val text = change.text("text")
        return when (change.text("action")) {
            LEARN -> MemoryKind.entries.firstOrNull { it.wire == change.text("kind") }?.let { kind -> text?.let { MemoryChange.Learn(kind, it) } }
            REPLACE -> id?.let { memory -> text?.let { MemoryChange.Replace(memory, it) } }
            MENTIONED -> id?.let(MemoryChange::Mentioned)
            RESOLVE -> id?.let(MemoryChange::Resolve)
            else -> null
        }
    }
}
