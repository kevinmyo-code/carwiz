package app.otto.bedrock

import app.otto.model.CarId
import app.otto.voice.AccountStop
import app.otto.voice.BodyPacking
import app.otto.voice.DailyLimitReached
import app.otto.voice.Distilled
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryKind
import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine.Who
import app.otto.voice.VoiceLog
import app.otto.voicetest.FakeModelLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class BedrockCallDistillerTest {
    private val key = BedrockKey("bedrock-api-key-abc", "us-east-2")
    private val logged = mutableListOf<String>()
    private val stops = mutableListOf<AccountStop>()
    private val call = PastCall(
        started = Instant.parse("2026-12-15T09:00:00Z"),
        car = "GTI",
        length = 2.minutes,
        lines = listOf(PastLine.Said(Who.User, "My car shakes above 60 on the highway", 1.seconds), PastLine.Said(Who.Otto, "How long has it done that?", 4.seconds), PastLine.Said(Who.User, "A week", 8.seconds)),
        garageCar = PastCallCar.Own(CarId("gti")),
    )

    private fun distiller(link: ModelLink, keys: BedrockKeys = BedrockKeys { key }) = BedrockCallDistiller(link, keys, { stops += it }, VoiceLog { logged += it })

    private fun answered(input: String, stop: String = "tool_use", tool: String = DistilAnswer.TOOL) =
        """{"output":{"message":{"role":"assistant","content":[{"toolUse":{"toolUseId":"tooluse_a","name":"$tool","input":$input}}]}},"stopReason":"$stop","usage":{"inputTokens":900,"outputTokens":60,"totalTokens":960}}"""

    private fun answering(text: String) = FakeModelLink(text.encodeToByteArray().toList().chunked(7).map { it.toByteArray() })

    private suspend fun distilled(link: ModelLink) = distiller(link).distill(call, emptyList(), emptyList(), emptyList())

    @Test
    fun aDistilIsOneConverseRequestWhoseToolInputBecomesTheChanges() = runTest {
        val link = answering(answered("""{"note": "Asked about a shake", "changes": [{"action": "learn", "kind": "issue", "text": "Shakes above 60 mph on the highway"}]}"""))

        val distilled = distilled(link)

        assertEquals(Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"))), distilled)
        val sent = link.asked.single()
        assertEquals("https://bedrock-runtime.us-east-2.amazonaws.com/model/us.anthropic.claude-haiku-4-5-20251001-v1:0/converse", sent.url)
        assertEquals(mapOf("Authorization" to "Bearer bedrock-api-key-abc", "Content-Type" to "application/json"), sent.headers)
        val choice = Json.parseToJsonElement(sent.body).jsonObject.getValue("toolConfig").jsonObject.getValue("toolChoice").jsonObject
        assertEquals(DistilAnswer.TOOL, choice.getValue("tool").jsonObject.getValue("name").jsonPrimitive.content)
    }

    @Test
    fun aDistilIsSentPlainBecauseBedrockDoesNotReadGzip() = runTest {
        val link = answering(answered("""{"note": "n", "changes": []}"""))

        distilled(link)

        assertEquals(BodyPacking.Plain, link.asked.single().packing)
    }

    @Test
    fun aDistilWithNoKeyIsTriedAgainLaterWithNothingSent() = runTest {
        val link = answering(answered("""{"note": "n", "changes": []}"""))

        val distilled = distiller(link, keys = { throw DailyLimitReached() }).distill(call, emptyList(), emptyList(), emptyList())

        assertEquals(Distilled.Retry(BedrockCallDistiller.NO_KEY), distilled)
        assertEquals(emptyList(), link.asked)
    }

    @Test
    fun aRefusalFailsWithAFixedReasonThatCarriesNothingBedrockSaid() = runTest {
        val link = answering("").apply { failure = ModelLinkRefused(429, """{"message": "My car shakes above 60 on the highway"}""") }
        assertEquals(Distilled.Failed(BedrockCallDistiller.REFUSED), distilled(link))
        assertEquals(emptyList(), stops)
    }

    @Test
    fun aRefusalBecauseOfTheAccountIsReportedAndFailsLikeAnyOther() = runTest {
        val link = answering("").apply { failure = ModelLinkRefused(402, "") }
        assertEquals(Distilled.Failed(BedrockCallDistiller.REFUSED), distilled(link))
        assertEquals(listOf(AccountStop.BedrockCredits), stops)
    }

    @Test
    fun anAnswerThatIsNotTheAskedToolInputFails() = runTest {
        val unreadable = listOf(
            "Sure! The user said their car shakes.",
            """{"output":{"message":{"role":"assistant","content":[{"text":"The car shakes."}]}},"stopReason":"end_turn"}""",
            answered("""{"note": "n", "changes": []}""", tool = "another_tool"),
            answered("""{"note": "n", "changes": [{"action": "resolve"}]}"""),
            answered("[]"),
        )
        unreadable.forEach { assertEquals(Distilled.Failed(BedrockCallDistiller.UNREADABLE), distilled(answering(it)), it) }
    }

    @Test
    fun anAnswerStoppedAtTheTokenLimitIsCutEvenWhenItsInputReads() = runTest {
        assertEquals(Distilled.Failed(BedrockCallDistiller.CUT), distilled(answering(answered("""{"note": "n", "changes": []}""", stop = "max_tokens"))))
    }

    @Test
    fun aModelThatDoesNotAnswerInTimeFails() = runTest {
        val silent = object : ModelLink by answering("") {
            override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> = flow { awaitCancellation() }
        }
        assertEquals(Distilled.Failed(BedrockCallDistiller.TIMED_OUT), distilled(silent))
    }

    @Test
    fun aRequestThatNeverReachedBedrockIsTriedAgainLater() = runTest {
        val unreachable = object : ModelLink by answering("") {
            override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> = flow { throw IllegalStateException("no route to host") }
        }
        assertEquals(Distilled.Retry(BedrockCallDistiller.NOT_SENT), distilled(unreachable))
    }

    @Test
    fun anAnswerCutAfterItsFirstBytesFails() = runTest {
        val cut = object : ModelLink by answering("") {
            override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> = flow {
                emit("""{"output":""".encodeToByteArray())
                throw IllegalStateException("connection reset")
            }
        }
        assertEquals(Distilled.Failed(BedrockCallDistiller.CUT), distilled(cut))
    }

    @Test
    fun theReasonsAreFixedTextThatHoldNoWordsFromTheCall() {
        assertEquals(
            setOf(
                "the distil got no model key",
                "the model did not answer in time",
                "the server or the model refused the distil",
                "the answer was not readable",
                "the distil did not reach the server",
                "the answer was cut off",
            ),
            BedrockCallDistiller.REASONS,
        )
    }

    @Test
    fun theLogNamesTheCallTheSizeAndTheTokensButNoWordsFromIt() = runTest {
        distilled(answering(answered("""{"note": "Asked about a shake", "changes": []}""")))

        assertTrue(logged.any { it.startsWith("distil sent call=${call.started.toEpochMilliseconds()} known=0 profile=0 diagnoses=0 transcript_chars=") }, logged.toString())
        assertTrue("distil answered stop=tool_use prompt_tokens=900 cached_tokens=0 cache_write_tokens=0 output_tokens=60" in logged, logged.toString())
        assertTrue(logged.none { "shake" in it }, logged.toString())
    }
}
