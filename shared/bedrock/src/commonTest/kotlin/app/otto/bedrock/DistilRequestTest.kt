package app.otto.bedrock

import app.otto.model.CarId
import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.voice.CallDiagnosis
import app.otto.voice.IssueState
import app.otto.voice.MemoryId
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileChoice
import app.otto.voice.Remembered
import app.otto.voice.RepairBudget
import app.otto.voice.RepairCase
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class DistilRequestTest {
    private val at = Instant.parse("2026-12-15T09:00:00Z")
    private val gti = CarId("gti")

    private fun said(who: Who, text: String) = PastLine.Said(who, text, 1.seconds)

    private fun call(lines: List<PastLine>, garageCar: PastCallCar = PastCallCar.Own(gti)) = PastCall(at, "GTI", 3.minutes, lines, garageCar = garageCar)

    private fun asked(call: PastCall, known: List<Remembered> = emptyList(), profile: List<ProfileAnswer> = emptyList(), cases: List<RepairCase> = emptyList()): String {
        val message = DistilRequest.body(call, known, profile, cases).getValue("messages").jsonArray.single().jsonObject
        assertEquals("user", message.getValue("role").jsonPrimitive.content)
        return message.getValue("content").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content
    }

    private fun schema(cases: List<RepairCase> = emptyList()): JsonObject {
        val tool = DistilRequest.body(call(listOf(said(Who.User, "Hi"))), emptyList(), emptyList(), cases).getValue("toolConfig").jsonObject
        return tool.getValue("tools").jsonArray.single().jsonObject.getValue("toolSpec").jsonObject.getValue("inputSchema").jsonObject.getValue("json").jsonObject
    }

    private fun profileSchema(): JsonObject =
        schema().getValue("properties").jsonObject.getValue("profile").jsonObject.getValue("properties").jsonObject

    @Test
    fun aShortCallIsSentWholeWithEachSpeakerNamed() {
        val sent = DistilRequest.transcript(listOf(said(Who.User, "It shakes"), said(Who.Otto, "Since when?"), PastLine.PhotoSent(2.seconds)))
        assertEquals("User: It shakes\nOtto: Since when?\nUser: [sent a photo]", sent)
    }

    @Test
    fun pastTheCapOttosLinesGoFirstThenTheUsersOldest() {
        val long = "x".repeat(5_000)
        val lines = listOf(said(Who.User, "a$long"), said(Who.Otto, "b$long"), said(Who.User, "c$long"), said(Who.Otto, "d$long"), said(Who.User, "e$long"), said(Who.User, "f$long"))
        val sent = DistilRequest.transcript(lines)
        assertTrue(sent.length <= DistilRequest.TRANSCRIPT_CHARS, "${sent.length}")
        assertEquals(listOf("User: c", "User: e", "User: f"), sent.lines().map { it.take(7) })
    }

    @Test
    fun theRequestNamesTheCarAndEachKnownMemoryById() {
        val issue = Remembered.OpenIssue(MemoryId("1-0"), "Shakes above 60 mph", at, setOf(at), gti, IssueState.Open)
        val fixed = Remembered.OpenIssue(MemoryId("1-1"), "Brakes squeal", at, setOf(at), gti, IssueState.Resolved(at))
        val text = asked(call(listOf(said(Who.User, "Still shaking"))), listOf(issue, fixed))
        assertTrue("Car: GTI" in text, text)
        assertTrue("- id 1-0, issue: Shakes above 60 mph" in text, text)
        assertTrue("- id 1-1, issue, resolved: Brakes squeal" in text, text)
        assertTrue("User: Still shaking" in text, text)
    }

    @Test
    fun aCallOnNoGarageCarSaysSo() {
        val text = asked(call(listOf(said(Who.User, "My friend's car")), garageCar = PastCallCar.NoCar))
        assertTrue("Car: none in the garage" in text, text)
        assertFalse("GTI" in text, text)
    }

    @Test
    fun theRequestShowsTheKnownProfileOrSaysThereIsNone() {
        val call = call(listOf(said(Who.User, "I do my own brakes")))
        assertTrue("Known profile:\n- tools: hand_tools\n- fix_preference: shop" in asked(call, profile = listOf(ProfileChoice.HandTools, ProfileChoice.Shop)))
        assertTrue("Known profile:\nnone" in asked(call))
    }

    @Test
    fun theRequestShowsAKnownBudgetAndShop() {
        val asked = asked(call(listOf(said(Who.User, "Hi"))), profile = listOf(RepairBudget(500), PreferredShop("Joe's Garage", "Springfield")))
        assertTrue("Known profile:\n- repair_budget: 500\n- preferred_shop: Joe's Garage, Springfield" in asked, asked)
    }

    @Test
    fun theRequestForcesTheOneAnswerTool() {
        val tools = DistilRequest.body(call(listOf(said(Who.User, "Hi"))), emptyList(), emptyList(), emptyList()).getValue("toolConfig").jsonObject
        assertEquals(listOf(DistilAnswer.TOOL), tools.getValue("tools").jsonArray.map { it.jsonObject.getValue("toolSpec").jsonObject.getValue("name").jsonPrimitive.content })
        assertEquals(DistilAnswer.TOOL, tools.getValue("toolChoice").jsonObject.getValue("tool").jsonObject.getValue("name").jsonPrimitive.content)
    }

    @Test
    fun theSchemaOffersEachFieldOnlyItsOwnValues() {
        val schema = profileSchema()
        assertEquals(setOf("hands_on", "tools", "answer_style", "fix_preference", "repair_budget", "preferred_shop"), schema.keys)
        assertEquals(listOf("short", "step_by_step", "technical"), schema.getValue("answer_style").jsonObject.getValue("enum").jsonArray.map { it.jsonPrimitive.content })
        assertEquals("integer", schema.getValue("repair_budget").jsonObject.getValue("type").jsonPrimitive.content)
        val shop = schema.getValue("preferred_shop").jsonObject
        assertEquals(setOf("name", "place"), shop.getValue("properties").jsonObject.keys)
        assertEquals(listOf("name"), shop.getValue("required").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun theDiagnosisOffersEveryRepairKindAndTheInstructionsNameThem() {
        val kinds = schema().getValue("properties").jsonObject.getValue("diagnosis").jsonObject.getValue("properties").jsonObject.getValue("kinds").jsonObject
        val offered = kinds.getValue("items").jsonObject.getValue("enum").jsonArray.map { it.jsonPrimitive.content }
        assertEquals(RepairKind.entries.map { it.wire }, offered)
        assertTrue(offered.joinToString(", ") in DistilRequest.INSTRUCTIONS)
        assertTrue("\"diagnosis\" is only for a call where Otto discussed a trouble code, such as P0171, or a problem with no code" in DistilRequest.INSTRUCTIONS)
    }

    @Test
    fun theRequestNumbersEachUnsettledDiagnosisWithItsProblemKindsAndRepair() {
        val misfire = RepairCase(at, CallDiagnosis(listOf("P0302"), listOf(RepairKind.IgnitionCoil, RepairKind.SparkPlugs)), RepairKind.IgnitionCoil)
        val leak = RepairCase(at, CallDiagnosis(emptyList(), listOf(RepairKind.OilPanGasket), Symptom.Leak))
        val call = call(listOf(said(Who.User, "Hi")))
        val listed = "Diagnoses not settled:\n1. P0302, likely ignition_coil, spark_plugs. Repair done: ignition_coil\n2. a leak, likely oil_pan_gasket. Repair done: none yet\n\nThe call:"
        assertTrue(listed in asked(call, cases = listOf(misfire, leak)), asked(call, cases = listOf(misfire, leak)))
        assertTrue("Diagnoses not settled:\nnone\n\nThe call:" in asked(call))
    }

    @Test
    fun aCallWithAnUnsettledDiagnosisMustAnswerForItsRepair() {
        val cases = listOf(RepairCase(at, CallDiagnosis(listOf("P0302"), listOf(RepairKind.IgnitionCoil)), RepairKind.IgnitionCoil))
        assertEquals(listOf("repairs", "note", "changes"), schema(cases).getValue("required").jsonArray.map { it.jsonPrimitive.content })
        val answers = schema(cases).getValue("properties").jsonObject.getValue("repairs").jsonObject.getValue("items").jsonObject.getValue("properties").jsonObject.getValue("worked").jsonObject
        assertEquals(listOf("yes", "no", "not_sure", "no_news"), answers.getValue("enum").jsonArray.map { it.jsonPrimitive.content })
        val asked = asked(call(listOf(said(Who.User, "Hi"))), cases = cases)
        assertTrue("Take the answer only from what the user said" in asked, asked)
        assertTrue("or only plans one, such as \"I'm going to replace it\"" in asked, asked)
    }

    @Test
    fun aCallWithNoUnsettledDiagnosisIsNotAskedAboutRepairs() {
        assertEquals(listOf("note", "changes"), schema().getValue("required").jsonArray.map { it.jsonPrimitive.content })
        assertFalse("repairs" in schema().getValue("properties").jsonObject)
        assertTrue(asked(call(listOf(said(Who.User, "Hi")))).endsWith("The call:\nUser: Hi"))
    }

    @Test
    fun theInstructionsKeepToCarTopicsAndSetAFieldFromWhatTheUserSaid() {
        assertTrue("Keep only car topics" in DistilRequest.INSTRUCTIONS)
        assertTrue("Never keep a name" in DistilRequest.INSTRUCTIONS)
        assertTrue("Set a field when the user said it in this call, in any words" in DistilRequest.INSTRUCTIONS)
        assertTrue("hands_on does_repairs, does their own repairs" in DistilRequest.INSTRUCTIONS)
        assertTrue("Never set one from a guess" in DistilRequest.INSTRUCTIONS)
        assertTrue("\"user_name\" is only for when Otto asked what to call the user" in DistilRequest.INSTRUCTIONS)
    }
}
