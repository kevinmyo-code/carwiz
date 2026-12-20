package app.otto.gates

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GateGuestCarTest {
    private val friendsCar = """{"tool": "use_another_car", "args": {"make": "Chrysler", "model": "Pacifica", "year": 2019, "reason": "friend"}}"""

    private fun case(fields: String) = GateCases.parse("X1", """{"name": "X1", "car": "accord_2016_setup", "recall": "off", $fields, "user": "It just clicks."}""")

    private fun texts(body: JsonObject): List<String> = body.getValue("messages").jsonArray.flatMap { message ->
        message.jsonObject.getValue("content").jsonArray.mapNotNull { block ->
            block.jsonObject["text"]?.jsonPrimitive?.content ?: block.jsonObject["toolResult"]?.jsonObject?.let(::result)
        }
    }

    private fun result(answered: JsonObject) = answered.getValue("content").jsonArray.single().jsonObject.getValue("json").jsonObject.getValue("result").jsonPrimitive.content

    @Test
    fun aSwitchInTheHistoryIsAnsweredByTheAppAndPutsTheGuestCarInTheFacts() {
        val history = """"history": [{"user": "This is about my friend's 2019 Pacifica."}, $friendsCar, {"otto": "Got it."}]"""
        val texts = texts(GateBody.of(case(history)))
        val facts = texts.first()
        assertTrue("Guest car (a friend's car, not in the garage): 2019 Chrysler Pacifica, as the user said; no scans." in facts, facts)
        assertFalse("Accord" in facts, facts)
        assertTrue(texts.any { it.startsWith("This call is now about the guest car, 2019 Chrysler Pacifica") }, texts.toString())
    }

    @Test
    fun aCallStartedOnAnUnknownGuestCarPutsItInTheFactsWithNoSwitchInTheHistory() {
        val texts = texts(GateBody.of(case(""""start_on": "guest_unknown"""")))
        val facts = texts.first()
        assertTrue("Guest car (another car, not in the garage)" in facts, facts)
        assertFalse("Accord" in facts, facts)
        assertFalse(texts.any { it.startsWith("This call is now about the guest car") }, texts.toString())
    }

    @Test
    fun anUnknownStartIsRefused() {
        val refused = assertFailsWith<IllegalArgumentException> { case(""""start_on": "guest_friend"""") }
        assertTrue("start_on" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun aSwitchStepThatScriptsItsOwnAnswerIsRefused() {
        val scripted = """{"tool": "use_garage_car", "args": {}, "response": "Back."}"""
        val refused = assertFailsWith<IllegalArgumentException> { case(""""history": [{"user": "Back to mine."}, $scripted, {"otto": "OK."}]""") }
        assertTrue("answers use_garage_car itself" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun aGuestReadInTheHistoryPutsItsScanInTheFacts() {
        val read = """{"tool": "connect_adapter", "args": {}}"""
        val history = """"guest_read": "pacifica_2019_p0300_frame", "history": [{"user": "My friend's Pacifica."}, $friendsCar, {"otto": "Plug it in."}, {"user": "Done."}, $read, {"otto": "Read it."}]"""
        val texts = texts(GateBody.of(case(history)))
        val facts = texts.first()
        assertTrue("Guest car (a friend's car, not in the garage): 2019 Chrysler Pacifica 3.6 L, decoded from its VIN; scanned just now, in this call only." in facts, facts)
        assertTrue("- Trouble codes: P0300 (Random/Multiple Cylinder Misfire Detected)." in facts, facts)
        assertFalse("Accord" in facts, facts)
        assertTrue(texts.any { it.startsWith("The adapter read the guest car, 2019 Chrysler Pacifica") }, texts.toString())
    }

    @Test
    fun aGuestReadStepNeedsAGuestReadPreset() {
        val read = """{"tool": "connect_adapter", "args": {}}"""
        val refused = assertFailsWith<IllegalArgumentException> { case(""""history": [{"user": "Read it."}, $read, {"otto": "OK."}]""") }
        assertTrue("guest_read" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun theAccordWithItsEngineMissingTurnsTheSetupGuideOn() {
        val body = GateBody.of(GateCases.parse("X1", """{"name": "X1", "car": "accord_2016_engine_missing", "recall": "off", "user": "Hi."}"""))
        val instructions = body.getValue("system").jsonArray.first().jsonObject.getValue("text").jsonPrimitive.content
        assertTrue("Before we start" in instructions)
    }
}
