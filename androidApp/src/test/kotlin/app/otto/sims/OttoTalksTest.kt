package app.otto.sims

import app.otto.voice.ConsultReply
import app.otto.voice.Consultant
import app.otto.voice.LanguageModel
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voicetest.FakeModelLink
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class OttoTalksTest {
    private val out: File = createTempDirectory("talks").toFile()
    private val limits = TalkLimits(ownerWait = 20.seconds, lookEvery = 5.milliseconds)
    private val key = "example-key-123"
    private val secrets = Secrets().apply { add(key) }

    @AfterTest
    fun deleteTheTalks() {
        out.deleteRecursively()
    }

    private fun scenario(name: String, turns: String = """[{"user": "It shakes at idle. What is it?"}]""", ownerIsLive: Boolean = true) = SimScenarios.parse(
        name,
        """
        {"name": "$name", "about": "An invented car.", "adapter": "connected",
         "garage": {"name": "2015 Honda Civic", "make": "HONDA", "model": "Civic", "year": 2015, "engine_liters": 1.8, "cylinders": 4, "fuel": "gasoline", "vin_saved": true},
         "car": {"vin": "19XFB2F50FE012345", "stored": ["P0302"], "live": {"rpm": 700, "coolant_c": 90}},
         "turns": $turns}
        """,
        out,
        ownerIsLive,
    )

    private suspend fun talks(scenarios: List<SimScenario>, meter: SpendMeter = SpendMeter(NanoUsd.ofUsd(0.25)), brain: (TalkBudget) -> Brain) =
        OttoTalks(out, meter, limits, secrets).all(scenarios, parallel = scenarios.size) { _, budget -> brain(budget) }

    private fun brain(model: LanguageModel, consultant: Consultant = SimConsultant(null)) = Brain(model, consultant)

    private suspend fun ottoSaid(name: String, turn: Int): String = withTimeout(20.seconds) {
        val file = File(out, "$name/otto-$turn.txt")
        while (!file.exists()) delay(5.milliseconds)
        file.readText()
    }

    private suspend fun ownerSays(name: String, turn: Int, words: String) = WholeFile.write(File(out, "$name/owner-$turn.txt"), words)

    private fun record(name: String): JsonObject = Json.parseToJsonElement(File(out, "$name.json").readText()).jsonObject

    private fun said(record: JsonObject, field: String) = record.getValue("turns").jsonArray.map { it.jsonObject.text(field) }

    @Test
    fun twoOwnersTalkAtOnceThroughTheirOwnMailboxes() = runBlocking {
        val names = listOf("shaky_civic", "loud_civic")
        val run = async { talks(names.map { scenario(it) }) { brain(EchoModel) } }
        for (name in names) {
            assertContains(ottoSaid(name, 1), "You said: It shakes at idle. What is it?")
            assertEquals(1, said(record(name), "user").size)
            ownerSays(name, 2, "Only $name, at 38 °C.")
        }
        for (name in names) {
            assertContains(ottoSaid(name, 2), "You said: Only $name, at 38 °C.")
            WholeFile.write(File(out, "$name/end.txt"), "")
        }
        run.await().forEach { assertNull(it.trouble) }
        assertEquals(listOf("It shakes at idle. What is it?", "Only loud_civic, at 38 °C."), said(record("loud_civic"), "user"))
        assertEquals("the talk is over after 2 turns", File(out, "loud_civic/over.txt").readText())
        assertEquals("0.25", Json.parseToJsonElement(File(out, "spend.json").readText()).jsonObject.getValue("cap_usd").jsonPrimitive.content)
    }

    @Test
    fun onlyALiveOwnerMayStartACaseThatHasNoTurns() {
        assertEquals(emptyList(), scenario("shaky_civic", turns = "[]").turns)
        assertFailsWith<IllegalArgumentException> { scenario("shaky_civic", turns = "[]", ownerIsLive = false) }
    }

    @Test
    fun ottoTellsALateDeeperLookBeforeTheOwnerSpeaksAgain() = runBlocking {
        val model = ScriptedModel(
            listOf(
                listOf(ModelEvent.Text("Cylinder 2 misfires."), ModelEvent.Finished(ModelFinish.Stop)),
                listOf(ModelEvent.ToolCall("consult", mapOf("question" to "What is behind P0302?")), ModelEvent.Finished(ModelFinish.Stop)),
                listOf(ModelEvent.Text("I'm on it."), ModelEvent.Finished(ModelFinish.Stop)),
                listOf(ModelEvent.Text("It's most likely the coil."), ModelEvent.Finished(ModelFinish.Stop)),
            ),
        )
        val slow = Consultant {
            delay(1_500)
            ConsultReply.Answered("The coil on cylinder 2.", reused = false)
        }
        val run = async { talks(listOf(scenario("shaky_civic"))) { brain(model, slow) } }
        ottoSaid("shaky_civic", 1)
        ownerSays("shaky_civic", 2, "Can you take a deeper look?")
        assertContains(ottoSaid("shaky_civic", 2), "It's most likely the coil.")
        WholeFile.write(File(out, "shaky_civic/end.txt"), "")
        run.await()
        val consult = record("shaky_civic").getValue("consults").jsonArray.single().jsonObject
        assertEquals("The coil on cylinder 2.", consult.text("answer"))
        assertContains(consult.text("facts"), "P0302")
        assertEquals("Can you take a deeper look?", consult.getValue("talk").jsonArray.last().jsonObject.text("said"))
    }

    @Test
    fun aTalkThatTheCapStopsKeepsItsTurnsAndSaysSo() = runBlocking {
        val dear = listOf(
            """{"type":"message_start","message":{"usage":{"input_tokens":2500000,"output_tokens":1}}}""",
            """{"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"Cylinder 2 misfires."}}""",
            """{"type":"message_delta","delta":{"stop_reason":"end_turn"},"usage":{"output_tokens":100}}""",
            """{"type":"message_stop"}""",
        ).joinToString("") { "data: $it\n\n" }.encodeToByteArray()
        val link = FakeModelLink(listOf(dear))
        val run = async { talks(listOf(scenario("shaky_civic"))) { budget -> brain(AnthropicHaiku.model(MeteredModelLink(link, budget), key)) } }
        assertContains(ottoSaid("shaky_civic", 1), "Cylinder 2 misfires.")
        ownerSays("shaky_civic", 2, "Why?")
        assertContains(run.await().single().trouble.orEmpty(), "the talk stopped in turn 2")
        assertContains(File(out, "shaky_civic/over.txt").readText(), "of the $0.2500 cap is spent")
        assertEquals(listOf("Cylinder 2 misfires."), said(record("shaky_civic"), "otto"))
        assertEquals(1, link.asked.size)
    }

    @Test
    fun aDeeperLookThatTheCapRefusesStopsTheTalk() = runBlocking {
        val model = ScriptedModel(
            listOf(
                listOf(ModelEvent.Text("Cylinder 2 misfires."), ModelEvent.Finished(ModelFinish.Stop)),
                listOf(ModelEvent.ToolCall("consult", mapOf("question" to "What is behind P0302?")), ModelEvent.Finished(ModelFinish.Stop)),
            ),
        )
        val neverAsked = Consultant { error("the backend was asked") }
        val run = async {
            talks(listOf(scenario("shaky_civic")), SpendMeter(NanoUsd.ofUsd(0.02))) { budget -> brain(model, MeteredConsultant(neverAsked, budget)) }
        }
        ottoSaid("shaky_civic", 1)
        ownerSays("shaky_civic", 2, "Can you take a deeper look?")
        assertContains(run.await().single().trouble.orEmpty(), "cap is spent")
        assertEquals(2, said(record("shaky_civic"), "user").size)
    }

    @Test
    fun theKeyIsInNoFileAfterAFailureThatNamesIt() = runBlocking {
        val link = FakeModelLink(emptyList()).apply { failure = IllegalArgumentException("Unexpected char in x-api-key value: $key") }
        val run = talks(listOf(scenario("shaky_civic"))) { budget -> brain(AnthropicHaiku.model(MeteredModelLink(link, budget), key)) }
        assertContains(run.single().trouble.orEmpty(), "the talk stopped in turn 1")
        val files = out.walk().filter(File::isFile).toList()
        assertEquals(setOf("over.txt", "shaky_civic.json", "spend.json"), files.map { it.name }.toSet())
        files.forEach { assertFalse(key in it.readText(), it.name) }
    }

    @Test
    fun aFolderThatHoldsAnEarlierRunIsLeftAlone() = runBlocking {
        val earlier = File(out, "shaky_civic.json").apply { writeText("paid for") }
        assertFailsWith<IllegalArgumentException> { talks(listOf(scenario("shaky_civic"))) { brain(EchoModel) } }
        assertEquals("paid for", earlier.readText())
    }
}
