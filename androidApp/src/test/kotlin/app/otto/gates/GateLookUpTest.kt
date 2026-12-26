package app.otto.gates

import app.otto.ui.carTools
import app.otto.voice.KnownIssues
import app.otto.voice.ModelEvent
import app.otto.voice.NoKnowledge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GateLookUpTest {
    private val causeAsked = "What's causing that code?"

    private val playbook = "The converter, most likely."

    private fun case(fields: String) =
        GateCases.parse("X1", """{"name": "X1", "car": "accord_2016_scanned_p0420", "recall": "off", "user": "$causeAsked"$fields}""")

    private fun blocks(body: JsonObject): List<Pair<String, JsonObject>> = body.getValue("messages").jsonArray.map { it.jsonObject }.flatMap { message ->
        message.getValue("content").jsonArray.map { message.getValue("role").jsonPrimitive.content to it.jsonObject }
    }

    @Test
    fun aLookedUpPlaybookStandsAfterTheUsersWordsBeforeOttosFirstRound() {
        val lookedUp = """, "looked_up": [{"tool": "code_playbook", "args": {"code": "P0420"}, "response": "$playbook"}]"""
        val blocks = blocks(GateBody.of(case(lookedUp)))
        val asked = blocks.indexOfFirst { (_, block) -> causeAsked in block["text"]?.jsonPrimitive?.content.orEmpty() }
        val (callRole, call) = blocks[asked + 1]
        val (answerRole, answer) = blocks[asked + 2]
        assertEquals("assistant" to JsonPrimitive("code_playbook"), callRole to call.getValue("toolUse").jsonObject["name"])
        assertEquals("user", answerRole)
        assertTrue(playbook in answer.getValue("toolResult").toString(), answer.toString())
        assertEquals(listOf("assistant", "user"), blocks.drop(asked + 1).map { it.first }.distinct())
    }

    @Test
    fun aLookUpTheCaseDoesNotScriptIsRefused() {
        val refused = assertFailsWith<IllegalStateException> { GateBody.of(case("")) }
        assertTrue("looked_up" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun aLookedUpFieldTheAppCouldNotRunIsRefused() {
        listOf("[]", """[{"tool": "connect_adapter", "args": {}, "response": "Connected."}]""").forEach { steps ->
            assertFailsWith<IllegalArgumentException>(steps) { case(""", "looked_up": $steps""") }
        }
    }

    @Test
    fun everyCopiedPlaybookRepairGuideAndAppCheckMatchesTheAppsText() = runBlocking {
        val cases = GateCases.all().associateBy { it.name }
        val copies = listOf("H10", "H14").map { it to cases.getValue(it).lookedUp } + ("AT3" to cases.getValue("AT3").turn.flatMap { it.calls })
        copies.forEach { (name, calls) ->
            assertTrue(calls.isNotEmpty(), name)
            calls.forEach { copy ->
                val call = ModelEvent.ToolCall(copy.tool, copy.args.mapValues { it.value.jsonPrimitive.content })
                assertEquals(carTools(cases.getValue(name).car.snapshot).run(call, KnownIssues(NoKnowledge)).told, copy.response, name)
            }
        }
    }
}
