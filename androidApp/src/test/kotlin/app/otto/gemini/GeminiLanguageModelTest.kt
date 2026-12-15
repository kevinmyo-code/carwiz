package app.otto.gemini

import app.otto.voice.AdapterSeen
import app.otto.model.TemperatureUnit
import app.otto.model.Units
import app.otto.voice.CarAlert
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot
import app.otto.voice.LiveBlock
import app.otto.voice.LiveState
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoBrief
import app.otto.voice.OttoTool
import app.otto.voice.Recall
import app.otto.voice.UserCue
import app.otto.voice.scannedWithNothingMissing
import app.otto.voice.noIssueRecords
import app.otto.voice.noLiveData
import app.otto.voice.nothingMissing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiLanguageModelTest {
    private val gti = scannedWithNothingMissing("GTI", Instant.parse("2026-12-11T08:00:00Z"), Instant.parse("2026-12-11T09:30:00Z"), listOf(CarCode("P0420", "Catalyst efficiency below threshold")))
    private val recall = Recall(listOf("does their own oil changes"), emptyList())
    private val asked = ModelRequest(gti, AdapterSeen.Before, noIssueRecords, listOf(ModelMessage.UserSaid("Any codes?")), noLiveData, TimeZone.UTC)

    @Test
    fun theReplyStreamsAsTextDeltasWithTheModelsThoughtsLeftOut() = runTest {
        assertEquals(
            listOf(ModelEvent.Text("The GTI has one code, "), ModelEvent.Text("P0420, a tired catalytic converter."), ModelEvent.Finished(ModelFinish.Stop)),
            answer("text/reply.sse"),
        )
    }

    @Test
    fun aFunctionCallBecomesAToolCallWithTextArguments() = runTest {
        assertEquals(
            listOf(
                ModelEvent.Text("Let me look. "),
                ModelEvent.ToolCall("read_freeze_frame", mapOf("reading" to "coolant_temp", "samples" to "3", "fresh" to "true")),
                ModelEvent.Finished(ModelFinish.Stop),
            ),
            answer("text/tool-call.sse"),
        )
    }

    @Test
    fun aBlockedPromptOrAnErrorEventFailsLoudly() = runTest {
        assertEquals("model blocked: PROHIBITED_CONTENT", assertFailsWith<GeminiFailed> { answer("text/blocked.sse") }.message)
        assertEquals("model refused: server_error_unavailable", assertFailsWith<GeminiFailed> { answer("text/error.sse") }.message)
    }

    @Test
    fun theRequestGoesToFlashLiteWithTheFixedBriefFirstAndTheCarFactsInTheFirstTurn() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        model.stream(asked).toList()
        val (id, body) = stream.asked.single()
        assertEquals("gemini-3.5-flash-lite", id)
        assertEquals(OttoBrief.instructions(Units.UsCustomary, gti), texts(body.getValue("systemInstruction").jsonObject).single())
        val first = contents(body).first()
        assertEquals("user", first.role)
        assertEquals(listOf(OttoBrief.facts(gti, AdapterSeen.Before, noIssueRecords, recall, Units.UsCustomary, TimeZone.UTC), "Any codes?", noLiveData.text), first.texts)
        assertEquals(setOf("systemInstruction", "tools", "contents", "generationConfig"), body.keys)
    }

    @Test
    fun theReplyThinksAtTheMinimalLevelSoThinkingCannotEatTheTokenLimit() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        GeminiLanguageModel(stream, Units.UsCustomary).apply { warmUp(recall) }.stream(asked).toList()
        assertEquals(
            Fixtures.parse("""{"maxOutputTokens": 800, "thinkingConfig": {"thinkingLevel": "minimal"}}"""),
            stream.asked.single().second.getValue("generationConfig"),
        )
    }

    @Test
    fun theBriefNamesTheUnitsTheModelWasGiven() = runTest {
        Units.entries.forEach { units ->
            val stream = FakeGeminiStream("text/reply.sse")
            GeminiLanguageModel(stream, units).apply { warmUp(recall) }.stream(asked).toList()
            val brief = texts(stream.asked.single().second.getValue("systemInstruction").jsonObject).single()
            assertEquals(OttoBrief.instructions(units, gti), brief)
            assertTrue(units.speed.spoken in brief, brief)
        }
    }

    @Test
    fun toolTurnsGoBackAsFunctionCallsAndResponsesWithTurnsOfOneRoleMerged() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val call = ModelEvent.ToolCall("read_freeze_frame", mapOf("reading" to "coolant_temp"))
        val conversation = asked.conversation + listOf(
            ModelMessage.OttoSaid("Let me look. "),
            ModelMessage.ToolCalled(call),
            ModelMessage.ToolAnswered("read_freeze_frame", "92 C"),
        )
        model.stream(asked.copy(conversation = conversation)).toList()
        val sent = contents(stream.asked.single().second)
        assertEquals(listOf("user", "model", "user"), sent.map { it.role })
        assertEquals(
            Fixtures.parse("""{"functionCall": {"name": "read_freeze_frame", "args": {"reading": "coolant_temp"}}}"""),
            sent[1].parts[1],
        )
        assertEquals(
            Fixtures.parse("""{"functionResponse": {"name": "read_freeze_frame", "response": {"result": "92 C"}}}"""),
            sent[2].parts.single(),
        )
    }

    @Test
    fun theLiveBlockRidesOnTheLatestUserMessageOnlySoEarlierTurnsStayCached() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val call = ModelEvent.ToolCall("read_freeze_frame", emptyMap())
        val conversation = asked.conversation + listOf(
            ModelMessage.OttoSaid("One code, P0420."),
            ModelMessage.UserSaid("Is it running hot?"),
            ModelMessage.ToolCalled(call),
            ModelMessage.ToolAnswered("read_freeze_frame", "no frame stored"),
        )
        val live = LiveBlock("Live values now: coolant temperature 195 °F, 1 s ago.", 1.seconds, LiveState.Sampling(emptyList()))
        model.stream(ModelRequest(gti, AdapterSeen.Before, noIssueRecords, conversation, live, TimeZone.UTC)).toList()
        val sent = contents(stream.asked.single().second)
        assertEquals(listOf("user", "model", "user", "model", "user"), sent.map { it.role })
        assertEquals(listOf(OttoBrief.facts(gti, AdapterSeen.Before, noIssueRecords, recall, Units.UsCustomary, TimeZone.UTC), "Any codes?"), sent[0].texts)
        assertEquals(listOf("Is it running hot?", live.text), sent[2].texts)
        assertEquals(1, stream.asked.single().second.toString().split("Live values now").size - 1)
    }

    @Test
    fun aUserCueAddsItsLineAfterTheLiveValuesOnTheLatestUserMessageOnly() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val conversation = asked.conversation + listOf(ModelMessage.OttoSaid("One code, P0420."), ModelMessage.UserSaid("Can you say that again?"))
        model.stream(asked.copy(conversation = conversation, cue = UserCue.Repeat)).toList()
        val sent = contents(stream.asked.single().second)
        assertEquals(listOf("user", "model", "user"), sent.map { it.role })
        val line = checkNotNull(UserCue.Repeat.line)
        assertEquals(listOf("Can you say that again?", noLiveData.text, line), sent[2].texts)
        assertEquals(1, stream.asked.single().second.toString().split(line).size - 1)
    }

    @Test
    fun everyRequestDeclaresOttosToolsWithTheirParameters() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        model.stream(asked).toList()
        val declarations = stream.asked.single().second.getValue("tools").jsonArray.single().jsonObject.getValue("functionDeclarations").jsonArray
        assertEquals(OttoTool.entries.map { it.toolName }, declarations.map { it.jsonObject.getValue("name").jsonPrimitive.content })
        val named = declarations.associateBy { it.jsonObject.getValue("name").jsonPrimitive.content }
        assertEquals(setOf("name", "description"), named.getValue("read_freeze_frame").jsonObject.keys)
        assertEquals(
            Fixtures.parse(
                """{"type": "object", "properties": {"seconds": {"type": "integer", "description": "How many seconds back to look, from 10 to 300."}}, "required": ["seconds"]}""",
            ),
            named.getValue("summarize_live_data").jsonObject.getValue("parameters"),
        )
    }

    @Test
    fun theSaveDetailsToolDeclaresEachDetailWithItsTypeAndRequiresNone() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        model.stream(asked).toList()
        val declared = stream.asked.single().second.getValue("tools").jsonArray.single().jsonObject.getValue("functionDeclarations").jsonArray
            .single { it.jsonObject.getValue("name").jsonPrimitive.content == "save_car_details" }.jsonObject
        val parameters = declared.getValue("parameters").jsonObject
        assertEquals(setOf("type", "properties"), parameters.keys)
        val properties = parameters.getValue("properties").jsonObject
        assertEquals(
            listOf("make", "model", "year", "engine_liters", "cylinders", "electric_motor", "fuel", "odometer_miles", "odometer_confirmed", "not_known"),
            properties.keys.toList(),
        )
        assertEquals(
            listOf("string", "integer", "number", "boolean"),
            listOf("make", "year", "engine_liters", "electric_motor").map { properties.getValue(it).jsonObject.getValue("type").jsonPrimitive.content },
        )
        assertEquals(
            Fixtures.parse("""{"type": "string", "enum": ["Gasoline", "Diesel", "Hybrid", "PlugInHybrid", "Electric", "FlexFuel", "NaturalGas", "Propane", "Hydrogen"], "description": "The fuel type."}"""),
            properties.getValue("fuel"),
        )
    }

    @Test
    fun aMetricPhoneDeclaresTheOdometerInKilometres() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        GeminiLanguageModel(stream, Units.Metric).apply { warmUp(recall) }.stream(asked).toList()
        val declared = stream.asked.single().second.getValue("tools").jsonArray.single().jsonObject.getValue("functionDeclarations").jsonArray
            .single { it.jsonObject.getValue("name").jsonPrimitive.content == "save_car_details" }.jsonObject
        val properties = declared.getValue("parameters").jsonObject.getValue("properties").jsonObject
        assertEquals("What the odometer shows now, in kilometres.", properties.getValue("odometer_kilometres").jsonObject.getValue("description").jsonPrimitive.content)
    }

    @Test
    fun aRequestThatAllowsNoToolsTellsGeminiToCallNoneButStillDeclaresThem() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        model.stream(asked.copy(toolsAllowed = false)).toList()
        val body = stream.asked.single().second
        assertEquals(Fixtures.parse("""{"functionCallingConfig": {"mode": "NONE"}}"""), body.getValue("toolConfig"))
        assertEquals(OttoTool.entries.size, body.getValue("tools").jsonArray.single().jsonObject.getValue("functionDeclarations").jsonArray.size)
    }

    @Test
    fun aToolCallsThoughtSignatureGoesBackWithItInTheNextRound() = runTest {
        val stream = FakeGeminiStream("text/tool-call-signed.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val call = model.stream(asked).toList().filterIsInstance<ModelEvent.ToolCall>().single()
        assertEquals(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "60")), call)
        val toolRound = asked.conversation + listOf(ModelMessage.ToolCalled(call), ModelMessage.ToolAnswered(call.name, "steady"))
        model.stream(asked.copy(conversation = toolRound)).toList()
        val sent = contents(stream.asked.last().second)
        assertEquals("c2lnbmVkLWJ5LWdlbWluaQ==", sent[1].parts.single().getValue("thoughtSignature").jsonPrimitive.content)
    }

    @Test
    fun twoIdenticalToolCallsInOneRoundKeepTheirOwnSignatures() = runTest {
        val stream = FakeGeminiStream("text/two-tool-calls-signed.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val (first, second) = model.stream(asked).toList().filterIsInstance<ModelEvent.ToolCall>()
        assertEquals(first, second)
        val toolRound = asked.conversation + listOf(
            ModelMessage.ToolCalled(first),
            ModelMessage.ToolAnswered(first.name, "790 rpm"),
            ModelMessage.ToolCalled(second),
            ModelMessage.ToolAnswered(second.name, "791 rpm"),
        )
        model.stream(asked.copy(conversation = toolRound)).toList()
        val calls = sentCalls(stream.asked.last().second)
        assertEquals(listOf("Zmlyc3Q=", null), calls.map { it["thoughtSignature"]?.jsonPrimitive?.content })
    }

    @Test
    fun aRepeatedToolCallInALaterTurnDoesNotTakeTheEarlierCallsSignature() = runTest {
        val stream = FakeGeminiStream("text/two-tool-calls-signed.sse", "text/tool-call-signed-again.sse", "text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val (first, second) = model.stream(asked).toList().filterIsInstance<ModelEvent.ToolCall>()
        val firstTurn = asked.conversation + listOf(
            ModelMessage.ToolCalled(first),
            ModelMessage.ToolAnswered(first.name, "790 rpm"),
            ModelMessage.ToolCalled(second),
            ModelMessage.ToolAnswered(second.name, "791 rpm"),
            ModelMessage.OttoSaid("It idles at 790."),
            ModelMessage.UserSaid("And now?"),
        )
        val third = model.stream(asked.copy(conversation = firstTurn)).toList().filterIsInstance<ModelEvent.ToolCall>().single()
        val secondTurn = firstTurn + listOf(ModelMessage.ToolCalled(third), ModelMessage.ToolAnswered(third.name, "2100 rpm"))
        model.stream(asked.copy(conversation = secondTurn)).toList()
        val calls = sentCalls(stream.asked.last().second)
        assertEquals(listOf("Zmlyc3Q=", null, "c2Vjb25k"), calls.map { it["thoughtSignature"]?.jsonPrimitive?.content })
    }

    @Test
    fun toolRoundsShareTheirTurnAndTheNextQuestionStartsANewOne() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val toolRound = asked.conversation + listOf(
            ModelMessage.ToolCalled(ModelEvent.ToolCall("read_freeze_frame", mapOf("reading" to "coolant_temp"))),
            ModelMessage.ToolAnswered("read_freeze_frame", "92 C"),
        )
        val nextQuestion = toolRound + listOf(ModelMessage.OttoSaid("It runs at 92 C."), ModelMessage.UserSaid("Is that hot?"))
        listOf(asked.conversation, toolRound, nextQuestion).forEach { model.stream(asked.copy(conversation = it)).toList() }
        val (first, round, next) = stream.turns.drop(1)
        assertEquals(first, round)
        assertNotEquals(first, next)
        assertEquals(first.id.substringBeforeLast('-'), next.id.substringBeforeLast('-'))
    }

    @Test
    fun aQuestionAskedAgainAfterAFailedTurnIsANewTurn() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val retried = asked.conversation + ModelMessage.UserSaid("Is that hot?")
        val again = retried + ModelMessage.UserSaid("Is that hot?")
        listOf(retried, again).forEach { model.stream(asked.copy(conversation = it)).toList() }
        assertNotEquals(stream.turns[1], stream.turns[2])
    }

    @Test
    fun aGuessedQuestionAndItsFinalWordsShareOneTurnSoTheDailyLimitCountsItOnce() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val answered = asked.conversation + ModelMessage.OttoSaid("One code, P0420.")
        val guessed = answered + ModelMessage.UserSaid("is it safe")
        val heard = answered + ModelMessage.UserSaid("Is it safe to drive?")
        val next = heard + listOf(ModelMessage.OttoSaid("Yes."), ModelMessage.UserSaid("Thanks."))
        listOf(guessed, heard, next).forEach { model.stream(asked.copy(conversation = it)).toList() }
        val (guess, final, after) = stream.turns.drop(1)
        assertEquals(guess, final)
        assertNotEquals(final, after)
    }

    @Test
    fun speechBeforeTheFirstQuestionRidesOnThatQuestionsTurnSoTheDailyLimitCountsThemOnce() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        val opening = stream.turns.single()
        model.warmUp(recall)
        model.stream(asked.copy(conversation = listOf(ModelMessage.OttoSaid("What do you drive?")) + asked.conversation)).toList()
        assertEquals(listOf(opening, opening), stream.turns)
    }

    @Test
    fun aDriveAlertIsANewAlertTurnAndEveryOtherTurnIsAVoiceTurn() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val heat = ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 117, limit = 115, unit = TemperatureUnit.Celsius)))
        val alerted = asked.conversation + listOf(ModelMessage.OttoSaid("One code, P0420."), heat)
        val allowed = alerted + listOf(ModelMessage.OttoSaid("The engine is hot."), ModelMessage.AppNoticed.BluetoothAllowed)
        val next = allowed + listOf(ModelMessage.OttoSaid("Thanks."), ModelMessage.UserSaid("Should I pull over?"))
        listOf(asked.conversation, alerted, allowed, next).forEach { model.stream(asked.copy(conversation = it)).toList() }
        val turns = stream.turns.drop(1)
        assertEquals(listOf(GeminiTurn.Kind.User, GeminiTurn.Kind.Alert, GeminiTurn.Kind.User, GeminiTurn.Kind.User), turns.map { it.kind })
        assertEquals(turns.size, turns.map { it.id }.toSet().size)
    }

    @Test
    fun eachCallNamesItsTurnsApart() = runTest {
        val turns = List(2) {
            val stream = FakeGeminiStream("text/reply.sse")
            GeminiLanguageModel(stream, Units.UsCustomary).apply { warmUp(recall) }.stream(asked).toList()
            stream.turns.last()
        }
        assertNotEquals(turns[0], turns[1])
    }

    @Test
    fun warmingUpOpensTheConnection() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        GeminiLanguageModel(stream, Units.UsCustomary).warmUp(recall)
        assertEquals(1, stream.warmUps)
    }

    private suspend fun answer(fixture: String): List<ModelEvent> {
        val model = GeminiLanguageModel(FakeGeminiStream(fixture), Units.UsCustomary)
        model.warmUp(recall)
        return model.stream(asked).toList()
    }

    private class Content(val role: String, val parts: List<JsonObject>) {
        val texts get() = parts.map { it.getValue("text").jsonPrimitive.content }
    }

    private fun contents(body: JsonObject) = body.getValue("contents").jsonArray.map {
        val content = it.jsonObject
        Content(content.getValue("role").jsonPrimitive.content, content.getValue("parts").jsonArray.map { part -> part.jsonObject })
    }

    private fun sentCalls(body: JsonObject) = contents(body).flatMap { it.parts }.filter { "functionCall" in it }

    private fun texts(content: JsonObject) = content.getValue("parts").jsonArray.map { it.jsonObject.getValue("text").jsonPrimitive.content }
}
