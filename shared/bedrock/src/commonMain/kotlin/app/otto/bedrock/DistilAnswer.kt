package app.otto.bedrock

import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.model.TroubleCodeFormat
import app.otto.model.UserName
import app.otto.voice.CallDiagnosis
import app.otto.voice.Distilled
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryId
import app.otto.voice.MemoryKind
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairAnswer
import app.otto.voice.RepairBudget
import app.otto.voice.RepairCase
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object DistilAnswer {
    const val TOOL = "remember_call"
    const val TOOL_DESCRIPTION = "Saves what Otto should remember from this call."
    private const val NOTE = "note"
    private const val CHANGES = "changes"
    private const val ACTION = "action"
    private const val KIND = "kind"
    private const val ID = "id"
    private const val TEXT = "text"
    const val ASK = "ask"
    private const val LEARN = "learn"
    private const val REPLACE = "replace"
    private const val MENTIONED = "mentioned"
    private const val RESOLVE = "resolve"
    const val USER_NAME = "user_name"
    const val NAME_DECLINED = "name_declined"
    const val PROFILE = "profile"
    const val SHOP_NAME = "name"
    const val SHOP_PLACE = "place"
    const val DIAGNOSIS = "diagnosis"
    const val DIAGNOSIS_CODES = "codes"
    const val DIAGNOSIS_KINDS = "kinds"
    const val DIAGNOSIS_SYMPTOM = "symptom"
    const val REPAIRS = "repairs"
    const val REPAIR_NUMBER = "number"
    const val REPAIR_KIND = "kind"
    const val REPAIR_WORKED = "worked"
    const val NO_NEWS = "no_news"

    private val ACTIONS = listOf(LEARN, REPLACE, MENTIONED, RESOLVE)
    private val KINDS = MemoryKind.entries.map { it.wire }

    fun schema(asksRepairs: Boolean): JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            if (asksRepairs) putJsonObject(REPAIRS) { repairsSchema() }
            putJsonObject(NOTE) { put("type", "string") }
            putJsonObject(USER_NAME) { put("type", "string") }
            putJsonObject(NAME_DECLINED) { put("type", "boolean") }
            putJsonObject(PROFILE) {
                put("type", "object")
                putJsonObject("properties") {
                    ProfileSlot.entries.forEach { slot -> putJsonObject(slot.wire) { slotSchema(slot) } }
                }
            }
            putJsonObject(DIAGNOSIS) { diagnosisSchema() }
            putJsonObject(CHANGES) {
                put("type", "array")
                putJsonObject("items") {
                    put("type", "object")
                    putJsonObject("properties") {
                        putJsonObject(ACTION) { oneOf(ACTIONS) }
                        putJsonObject(KIND) { oneOf(KINDS) }
                        putJsonObject(ID) { put("type", "string") }
                        putJsonObject(TEXT) { put("type", "string") }
                        putJsonObject(ASK) { put("type", "string") }
                    }
                    putJsonArray("required") { add(ACTION) }
                }
            }
        }
        putJsonArray("required") {
            if (asksRepairs) add(REPAIRS)
            add(NOTE)
            add(CHANGES)
        }
    }

    fun of(answer: JsonObject, cases: List<RepairCase>): Distilled.Changes? {
        val note = answer.text(NOTE).orEmpty()
        val changes = (answer[CHANGES] as? JsonArray ?: return null).map { (it as? JsonObject)?.let(::change) ?: return null }
        val profile = when (val fields = answer[PROFILE]) {
            null, JsonNull -> emptyList()
            is JsonObject -> fields.mapNotNull { (slot, value) -> if (value == JsonNull) null else answer(slot, value) ?: return null }
            else -> return null
        }
        return Distilled.Changes(note, changes, name(answer), profile, diagnosis(answer), repairs(answer, cases))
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

    private fun diagnosis(answer: JsonObject): CallDiagnosis? {
        val fields = answer[DIAGNOSIS] as? JsonObject ?: return null
        val codes = fields.texts(DIAGNOSIS_CODES).map { it.trim().uppercase() }.filter(TroubleCodeFormat::matches).distinct()
        val kinds = fields.texts(DIAGNOSIS_KINDS).mapNotNull(RepairKind::ofWire).distinct().take(CallDiagnosis.MOST_KINDS)
        val symptom = if (codes.isEmpty()) fields.text(DIAGNOSIS_SYMPTOM)?.let(Symptom::ofWire) else null
        return if (kinds.isEmpty() || codes.isEmpty() && symptom == null) null else CallDiagnosis(codes, kinds, symptom)
    }

    private fun repairs(answer: JsonObject, cases: List<RepairCase>): List<RepairAnswer> =
        (answer[REPAIRS] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let { repair -> repair(repair, cases) } }.distinctBy { it.case }

    private fun repair(repair: JsonObject, cases: List<RepairCase>): RepairAnswer? {
        val number = (repair[REPAIR_NUMBER] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull ?: return null
        val case = cases.getOrNull(number - 1) ?: return null
        val worked = repair.text(REPAIR_WORKED)?.let(RepairWorked::ofWire) ?: return null
        val kind = repair.text(REPAIR_KIND)?.let { RepairKind.ofWire(it) ?: return null } ?: case.repair ?: return null
        return RepairAnswer(case, kind, worked)
    }

    private fun change(change: JsonObject): MemoryChange? {
        val id = change.text(ID)?.let(::MemoryId)
        val text = change.text(TEXT)
        val ask = change.text(ASK)
        return when (change.text(ACTION)) {
            LEARN -> MemoryKind.entries.firstOrNull { it.wire == change.text(KIND) }?.let { kind -> text?.let { MemoryChange.Learn(kind, it, ask) } }
            REPLACE -> id?.let { memory -> text?.let { MemoryChange.Replace(memory, it, ask) } }
            MENTIONED -> id?.let(MemoryChange::Mentioned)
            RESOLVE -> id?.let(MemoryChange::Resolve)
            else -> null
        }
    }

    private fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotEmpty() }

    private fun JsonObject.texts(name: String): List<String> =
        (get(name) as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.takeIf { value -> value.isString }?.content }

    private fun JsonObjectBuilder.slotSchema(slot: ProfileSlot) = when (slot) {
        ProfileSlot.RepairBudget -> put("type", "integer")
        ProfileSlot.PreferredShop -> shopSchema()
        ProfileSlot.HandsOn, ProfileSlot.Tools, ProfileSlot.AnswerStyle, ProfileSlot.FixPreference -> oneOf(ProfileChoice.entries.filter { it.slot == slot }.map { it.wire })
    }

    private fun JsonObjectBuilder.diagnosisSchema() {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject(DIAGNOSIS_CODES) {
                put("type", "array")
                putJsonObject("items") { put("type", "string") }
            }
            putJsonObject(DIAGNOSIS_KINDS) {
                put("type", "array")
                putJsonObject("items") { oneOf(RepairKind.entries.map { it.wire }) }
            }
            putJsonObject(DIAGNOSIS_SYMPTOM) { oneOf(Symptom.entries.map { it.wire }) }
        }
        putJsonArray("required") { add(DIAGNOSIS_KINDS) }
    }

    private fun JsonObjectBuilder.repairsSchema() {
        put("type", "array")
        putJsonObject("items") {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject(REPAIR_NUMBER) { put("type", "integer") }
                putJsonObject(REPAIR_KIND) { oneOf(RepairKind.entries.map { it.wire }) }
                putJsonObject(REPAIR_WORKED) { oneOf(RepairWorked.entries.map { it.wire } + NO_NEWS) }
            }
            putJsonArray("required") {
                add(REPAIR_NUMBER)
                add(REPAIR_WORKED)
            }
        }
    }

    private fun JsonObjectBuilder.shopSchema() {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject(SHOP_NAME) { put("type", "string") }
            putJsonObject(SHOP_PLACE) { put("type", "string") }
        }
        putJsonArray("required") { add(SHOP_NAME) }
    }

    private fun JsonObjectBuilder.oneOf(values: Collection<String>) {
        put("type", "string")
        putJsonArray("enum") { values.forEach { add(it) } }
    }
}
