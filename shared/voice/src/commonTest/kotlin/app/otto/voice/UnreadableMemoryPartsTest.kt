package app.otto.voice

import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.PartsChange
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private fun fact(rest: String, id: String = "shake") = factKey("shake") to """{"id":"$id","text":"Changed","learnedMs":5,$rest}"""

private const val AT = """{"atMs":$THIRD_CALL}"""

private fun trait(slot: String, rest: String) = traitKey(slot) to """{"slot":"$slot","learnedMs":5$rest}"""

class UnreadableMemoryPartsTest {
    private val unreadable: List<Pair<PartKey, String>> = listOf(
        partKey("somethingNew") to "true",
        partKey("somethingNew", "shake") to """{"id":"shake","kind":"user","text":"Changed","learnedMs":5,"sourcesMs":[5]}""",
        partKey() to "{}",
        partKey("fact") to """{"id":"shake","kind":"user","text":"Changed","learnedMs":5,"sourcesMs":[5]}""",
        partKey("fact", "shake", "x") to """{"id":"shake","kind":"user","text":"Changed","learnedMs":5,"sourcesMs":[5]}""",
        fact(""""kind":"user","sourcesMs":[5]""", id = "other"),
        fact(""""kind":"dream","sourcesMs":[5]"""),
        fact(""""kind":"user","sourcesMs":[]"""),
        fact(""""kind":"car","sourcesMs":[5]"""),
        fact(""""kind":"issue","sourcesMs":[5]"""),
        fact(""""kind":"user","sourcesMs":[5],"car":"GTI""""),
        fact(""""kind":"car","sourcesMs":[5],"car":"GTI","resolvedMs":6"""),
        fact(""""kind":"user","sourcesMs":[5,5]"""),
        fact(""""kind":"user","sourcesMs":[6,5]"""),
        fact(""""kind":"user","sourcesMs":[5,6],"wordings":[{"callMs":5,"text":"A"}]"""),
        fact(""""kind":"user","sourcesMs":[5],"wordings":[{"callMs":5,"text":"A"},{"callMs":6,"text":"B"}]"""),
        fact(""""kind":"user","sourcesMs":[5],"wordings":[{"callMs":5,"text":"A"},{"callMs":5,"text":"B"}]"""),
        fact(""""kind":"user","sourcesMs":[5,6],"wordings":[{"callMs":6,"text":"A"},{"callMs":5,"text":"B"}]"""),
        noteKeyAt(FIRST_CALL) to """{"callMs":5,"text":"Changed"}""",
        partKey("note", "0$FIRST_CALL") to """{"callMs":$FIRST_CALL,"text":"Changed"}""",
        partKey("note", "monday") to """{"callMs":$FIRST_CALL,"text":"Changed"}""",
        trait("pets", ""","choice":"hand_tools""""),
        trait("tools", ""","choice":"a_robot""""),
        trait("tools", ""","choice":"shop""""),
        trait("tools", ""),
        trait("tools", ""","choice":"full_garage","amount":5"""),
        trait("repair_budget", ""),
        trait("repair_budget", ""","amount":0"""),
        trait("repair_budget", ""","amount":5,"name":"Joe's""""),
        trait("preferred_shop", ""","place":"Springfield""""),
        trait("preferred_shop", ""","name":" """"),
        traitKey("tools") to """{"slot":"hands_on","choice":"mechanic","learnedMs":5}""",
        partKey("deletedCall") to "{}",
        partKey("deletedCall", "monday") to "{}",
        partKey("deletedCall", "0$FIRST_CALL") to "{}",
        partKey("deletedCall", "$FIRST_CALL", "x") to "{}",
        partKey("forgotten") to AT,
        partKey("forgotten", "fact") to AT,
        partKey("forgotten", "fact", "shake", "x") to AT,
        partKey("forgotten", "dream", "shake") to AT,
        partKey("forgotten", "forgotten", "fact", "shake") to AT,
        partKey("forgotten", "deletedCall", "$FIRST_CALL") to AT,
        forgottenKey(partKey("note", "0$FIRST_CALL")) to AT,
        forgottenKey(partKey("note", "monday")) to AT,
        forgottenKey(traitKey("pets")) to AT,
        forgottenKey(factKey("shake")) to "{}",
        forgottenKey(factKey("shake")) to """{"atMs":"$THIRD_CALL"}""",
        partKey("forgotEverything", "x") to AT,
        forgotEverythingKey to "{}",
        forgotEverythingKey to """{"atMs":"soon"}""",
        partKey("brought") to """{"callsMs":[5]}""",
        partKey("brought", "monday") to """{"callsMs":[5]}""",
        partKey("brought", "$FIRST_CALL", "x") to """{"callsMs":[5]}""",
        broughtKey(callAt(FIRST_CALL)) to "{}",
        broughtKey(callAt(FIRST_CALL)) to """{"callsMs":["5"]}""",
        broughtKey(callAt(FIRST_CALL)) to """{"callsMs":[6,5]}""",
        broughtKey(callAt(FIRST_CALL)) to """{"callsMs":[5,5]}""",
    )

    private val forgotten = jsonParts(deletedCallKey(FIRST_CALL) to "{}", forgottenKey(factKey("shake")) to AT, forgotEverythingKey to AT)

    private suspend fun assertLeftAlone(key: PartKey, body: JsonElement) {
        val phone = phoneHolding(wholeMemory, someMarks)
        val before = phone.parts()
        assertNotNull(phone.synced.update(Arriving.Nothing) { PartsChange(mapOf(key to body), emptySet()) { after -> someMarks.also { assertEquals(before, after, "$key $body") } } })
        assertEquals(before, phone.parts(), "$key $body")
        assertEquals(0, phone.file.writes, "$key $body")
        assertEquals(null, phone.synced.merge(key, body, body), "$key $body")
    }

    @Test
    fun aPartThisAppCannotReadIsNotPlacedAndNotMerged() = runTest {
        unreadable.forEach { (key, text) -> assertLeftAlone(key, jsonParts(key to text).getValue(key)) }
    }

    @Test
    fun aWrongTypeAnywhereInAPartLeavesThePartAlone() = runTest {
        (phoneHolding(wholeMemory).parts() + forgotten).forEach { (key, body) -> wrongTypes(body).forEach { assertLeftAlone(key, it) } }
    }

    @Test
    fun aPartIsNotMergedWhenEitherSideCannotBeRead() {
        val synced = MemoryPhone().synced
        val key = traitKey("tools")
        fun json(choice: String) = jsonParts(key to """{"slot":"tools","choice":"$choice","learnedMs":5}""").getValue(key)
        assertNotNull(synced.merge(key, json("hand_tools"), json("full_garage")))
        assertEquals(null, synced.merge(key, json("hand_tools"), json("a_robot")))
        assertEquals(null, synced.merge(key, json("a_robot"), json("hand_tools")))
    }

    @Test
    fun aPartWithAFieldFromANewerAppIsPlacedWithoutIt() = runTest {
        val phone = MemoryPhone()
        phone.take(jsonParts(noteKeyAt(FIRST_CALL) to """{"callMs":$FIRST_CALL,"text":"Asked","mood":"happy"}"""))
        assertEquals(mapOf(noteKeyAt(FIRST_CALL) to """{"callMs":$FIRST_CALL,"text":"Asked"}"""), phone.texts())
    }

    private fun wrongTypes(body: JsonElement): List<JsonElement> = when (body) {
        is JsonObject -> listOf(JsonPrimitive("wrong"), JsonNull, JsonArray(listOf(body))) + body.flatMap { (name, value) -> wrongTypes(value).filter { it != JsonNull }.map { JsonObject(body + (name to it)) } }
        is JsonArray -> listOf(JsonPrimitive("wrong"), JsonObject(mapOf("wrong" to body))) +
            body.indices.flatMap { at -> wrongTypes(body[at]).map { wrong -> JsonArray(body.mapIndexed { index, value -> if (index == at) wrong else value }) } }
        is JsonPrimitive -> listOf(JsonArray(listOf(body)), JsonObject(mapOf("wrong" to body))) + if (body.isString) JsonPrimitive(5) else JsonPrimitive(body.content)
    }
}
