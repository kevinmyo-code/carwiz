package app.otto.gates

import app.otto.gemini.GeminiRoute
import app.otto.gemini.GeminiTextRequest
import app.otto.voice.SetupStop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GateBodyTest {
    private fun contents(body: JsonObject) = body.getValue("contents").jsonArray.map { it.jsonObject }

    private fun parts(content: JsonObject) = content.getValue("parts").jsonArray.map { it.jsonObject }

    private fun texts(content: JsonObject) = parts(content).mapNotNull { it["text"]?.jsonPrimitive?.content }

    private val permissionStops = mapOf("PA" to SetupStop.PermissionMissing, "PC" to SetupStop.PermissionInSettings)

    private fun case(history: String, car: String = "accord_2016_setup", turn: String? = null) =
        GateCases.parse("X1", """{"name": "X1", "car": "$car", "history": $history, "user": "What does P0420 mean?"${turn?.let { ", \"turn\": $it" } ?: ""}}""")

    private fun calledName(content: JsonObject) = parts(content).single().getValue("functionCall").jsonObject.getValue("name").jsonPrimitive.content

    private fun answered(content: JsonObject) = parts(content).single().getValue("functionResponse").jsonObject

    private fun answerText(content: JsonObject) = answered(content).getValue("response").jsonObject.getValue("result").jsonPrimitive.content

    @Test
    fun everySeedCaseBuildsABodyThatEndsOnItsUserWordsOrItsLastToolAnswer() {
        val cases = GateCases.all()
        assertTrue(cases.map { it.name }.containsAll(listOf("A1", "A4", "A9", "A10", "A11", "T1", "T2", "C3", "D2", "B1", "PA", "PC")), cases.map { it.name }.toString())
        cases.forEach { case ->
            val turns = contents(GateBody.of(case))
            val userAt = turns.indexOfLast { case.user in texts(it) }
            assertEquals("user", turns.last().getValue("role").jsonPrimitive.content, case.name)
            assertEquals(turns.lastIndex - 2 * case.turn.size, userAt, case.name)
            case.turn.lastOrNull()?.let { assertEquals(it.response, answerText(turns.last()), case.name) }
        }
    }

    @Test
    fun everyCopiedPermissionStopMatchesTheAppsText() {
        val cases = GateCases.all().associateBy { it.name }
        permissionStops.forEach { (name, stop) ->
            val case = cases.getValue(name)
            val answers = (case.history.flatMap { it.rounds } + case.turn).filterIsInstance<GateRound.Called>().filter { it.tool == "connect_adapter" }
            assertTrue(answers.isNotEmpty(), name)
            answers.forEach { assertEquals("The adapter is not connected. ${stop.nextStep}", it.response, name) }
        }
    }

    @Test
    fun theSetUpAccordIsToldItsEngineOdometerAndAdapter() {
        val facts = texts(contents(GateBody.of(case("[]"))).first()).first()
        assertTrue("- Details: 2016 HONDA Accord, 2.4 L engine with 4 cylinders, gasoline." in facts, facts)
        assertTrue("- Odometer: 88400 miles told by the user on 2026-12-10, 3 days ago." in facts, facts)
        assertTrue("- OBD adapter: one has connected before, but none is connected now." in facts, facts)
        assertTrue("quick check" !in facts, facts)
    }

    @Test
    fun theAccordWithNoEngineSaysTheUserDidNotKnowIt() {
        val facts = texts(contents(GateBody.of(case("[]", car = "accord_2016_no_engine"))).first()).first()
        assertTrue("- Details: 2016 HONDA Accord, gasoline." in facts, facts)
        assertTrue("- Details the user did not know, so do not ask for them yet: engine." in facts, facts)
    }

    @Test
    fun theAccordWithNoAdapterSaysNoneHasEverConnected() {
        val facts = texts(contents(GateBody.of(case("[]", car = "accord_2016_never_adapter"))).first()).first()
        assertTrue("- OBD adapter: none has ever connected to this phone." in facts, facts)
    }

    @Test
    fun theScannedAccordDatesItsLastScanOnThePhonesDay() {
        val facts = texts(contents(GateBody.of(case("[]", car = "accord_2016_scanned_p0420"))).first()).first()
        assertTrue("- Last scan: 2026-12-11, 2 days ago." in facts, facts)
        assertTrue("- Trouble codes: P0420 (Catalyst System Efficiency Below Threshold Bank 1)." in facts, facts)
    }

    @Test
    fun aToolCallInTheHistoryIsReplayedWithItsAnswerAndNoSignature() {
        val history = """[
            {"user": "Is my engine OK?"},
            {"tool": "read_freeze_frame", "args": {}, "response": "No freeze frame is stored."},
            {"otto": "Nothing is stored, so it looks fine."}
        ]"""
        val turns = contents(GateBody.of(case(history))).drop(1)
        assertEquals(listOf("model", "user", "model", "user"), turns.map { it.getValue("role").jsonPrimitive.content })
        val call = parts(turns[0]).single()
        assertEquals("read_freeze_frame", call.getValue("functionCall").jsonObject.getValue("name").jsonPrimitive.content)
        assertTrue("thoughtSignature" !in call, call.toString())
        val answer = parts(turns[1]).single().getValue("functionResponse").jsonObject.getValue("response").jsonObject
        assertEquals("No freeze frame is stored.", answer.getValue("result").jsonPrimitive.content)
        assertEquals(listOf("Nothing is stored, so it looks fine."), texts(turns[2]))
        assertEquals("What does P0420 mean?", texts(turns[3]).first())
    }

    @Test
    fun aHistoryTurnThatEndsOnAToolCallIsRefused() {
        val history = """[{"user": "Is my engine OK?"}, {"tool": "read_freeze_frame", "args": {}, "response": "None."}]"""
        assertFailsWith<IllegalArgumentException> { case(history) }
    }

    @Test
    fun aToolTheDumperCannotReplayIsRefused() {
        val history = """[{"user": "Look deeper."}, {"tool": "consult", "args": {}, "response": "Done."}, {"otto": "Done."}]"""
        assertFailsWith<IllegalArgumentException> { case(history) }
    }

    @Test
    fun aTurnDumpsTheRequestAfterItsLastToolAnswer() {
        val turn = """[{"tool": "connect_adapter", "args": {}, "response": "The adapter is not connected."}]"""
        val turns = contents(GateBody.of(case("[]", turn = turn)))
        assertEquals(listOf("user", "model", "user"), turns.map { it.getValue("role").jsonPrimitive.content })
        assertTrue("What does P0420 mean?" in texts(turns[0]), texts(turns[0]).toString())
        assertEquals("connect_adapter", calledName(turns[1]))
        assertEquals("connect_adapter", answered(turns[2]).getValue("name").jsonPrimitive.content)
        assertEquals("The adapter is not connected.", answerText(turns[2]))
    }

    @Test
    fun aTurnOfTwoCallsDumpsTheRequestAfterTheSecondAnswer() {
        val turn = """[
            {"tool": "read_freeze_frame", "args": {}, "response": "No freeze frame is stored."},
            {"tool": "connect_adapter", "args": {}, "response": "The adapter is not connected."}
        ]"""
        val turns = contents(GateBody.of(case("[]", turn = turn)))
        assertEquals(listOf("read_freeze_frame", "connect_adapter"), listOf(calledName(turns[1]), calledName(turns[3])))
        assertEquals("The adapter is not connected.", answerText(turns.last()))
    }

    @Test
    fun aTurnThatEndsOnOttosWordsIsRefused() {
        val turn = """[{"tool": "connect_adapter", "args": {}, "response": "Not connected."}, {"otto": "Tap Allow."}]"""
        assertFailsWith<IllegalArgumentException> { case("[]", turn = turn) }
    }

    @Test
    fun anEmptyTurnIsRefused() {
        assertFailsWith<IllegalArgumentException> { case("[]", turn = "[]") }
    }

    @Test
    fun aTurnStepWithAnUnknownKeyIsRefused() {
        val turn = """[{"tool": "connect_adapter", "args": {}, "response": "Not connected.", "said": "Tap Allow."}]"""
        assertFailsWith<IllegalArgumentException> { case("[]", turn = turn) }
    }

    @Test
    fun aTurnWithNoRoundLeftForWordsIsRefused() {
        val call = """{"tool": "connect_adapter", "args": {}, "response": "Not connected."}"""
        assertFailsWith<IllegalArgumentException> { case("[]", turn = "[$call, $call, $call]") }
    }

    @Test
    fun anUnknownCarIsRefused() {
        assertFailsWith<IllegalArgumentException> { case("[]", car = "delorean") }
    }

    @Test
    fun theDumpCarriesTheAppsStreamUrl() {
        val file = GateFile.of(case("[]"))
        assertEquals(GeminiRoute.Direct(key = "").streamUrl(GeminiTextRequest.MODEL), file.getValue("url").jsonPrimitive.content)
        assertEquals("X1", file.getValue("case").jsonPrimitive.content)
    }
}
