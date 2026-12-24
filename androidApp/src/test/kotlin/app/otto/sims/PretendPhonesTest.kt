package app.otto.sims

import app.otto.backend.HttpAnswer
import app.otto.backend.HttpMethod
import app.otto.backend.HttpRequest
import app.otto.backend.OkHttpCalls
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest

class PretendPhonesTest {
    private val out: File = createTempDirectory("phones").toFile()
    private val secrets = Secrets()
    private val meter = SpendMeter(NanoUsd.ofUsd(0.25))
    private val server = FakeBackend()
    private val backend = Backend(server, "https://backend.example")
    private val tokens = listOf("install-token-1", FakeBackend.ANTHROPIC_TOKEN, "cartesia-token-1", "bedrock-key-1")

    @AfterTest
    fun deleteTheTalks() {
        out.deleteRecursively()
    }

    private fun scenario(name: String) = SimScenarios.parse(
        name,
        """
        {"name": "$name", "about": "An invented car.", "adapter": "connected",
         "garage": {"name": "2015 Honda Civic", "make": "HONDA", "model": "Civic", "year": 2015, "engine_liters": 1.8, "cylinders": 4, "fuel": "gasoline", "vin_saved": true},
         "car": {"vin": "19XFB2F50FE012345", "stored": ["P0302"], "live": {"rpm": 700, "coolant_c": 90}},
         "turns": [{"user": "It shakes at idle. What is it?"}]}
        """,
        out,
        ownerIsLive = true,
    )

    private suspend fun talks(haiku: HaikuStream, vararg names: String, turns: Int = 1, backend: Backend = this.backend): List<SimRecord> {
        val talks = OttoTalks(out, meter, TalkLimits(turns, ownerWait = 20.seconds, lookEvery = 5.milliseconds), secrets)
        return PretendPhones(out, backend, haiku, secrets).during(names.toList()) { phoneOf ->
            talks.all(names.map(::scenario), parallel = names.size) { scenario, budget -> phoneOf(scenario.name).brain(budget) }
        }
    }

    private suspend fun waitFor(file: File) = withTimeout(20.seconds) { while (!file.exists()) delay(5.milliseconds) }

    private fun tokenFiles() = InstallTokenFiles(out).left().map { it.name }

    @Test
    fun aRunMakesItsOwnFolderForTheTokenFiles() = runBlocking {
        out.deleteRecursively()
        PretendPhones(out, backend, HaikuStream(), secrets).during(listOf("civic")) { assertEquals(listOf("civic.install-token"), tokenFiles()) }
        assertEquals(emptyList(), tokenFiles())
    }

    @Test
    fun theTalksOfOneCarShareOnePhoneThatIsDeletedAtTheEnd() = runBlocking {
        val haiku = HaikuStream(HaikuStream.says("Cylinder 2 misfires."), HaikuStream.says("Cylinder 2 misfires."))
        talks(haiku, "civic--words", "civic--adapter").forEach { assertNull(it.trouble) }
        assertEquals(1, server.count(FakeBackend.REGISTER))
        assertEquals("""{"device":"phone"}""", server.sent.first().json)
        assertEquals(listOf<String?>("install-token-1"), server.tokensOf("POST /voice_tokens"))
        assertEquals(listOf<String?>("install-token-1"), server.tokensOf("DELETE /install"))
        assertEquals(listOf(FakeBackend.ANTHROPIC_TOKEN, FakeBackend.ANTHROPIC_TOKEN), haiku.tokens.toList())
        assertEquals(emptyList(), tokenFiles())
    }

    @Test
    fun eachCarHasAPhoneOfItsOwnAndNothingElseIsSentDespiteAnAppCheckOffer() = runBlocking {
        talks(HaikuStream(HaikuStream.says("A misfire."), HaikuStream.says("A misfire.")), "civic", "accord--words")
        assertEquals(setOf(FakeBackend.REGISTER, "POST /voice_tokens", "DELETE /install"), server.asked())
        assertEquals(setOf<String?>("install-token-1", "install-token-2"), server.tokensOf("DELETE /install").toSet())
    }

    @Test
    fun aRefusalStopsBothTalksWithItsReasonAndIsNeverAskedAgain() = runBlocking {
        for ((status, why) in listOf(403 to "app_check", 429 to "daily_limit", 429 to "spend_limit", 429 to "all_installs_limit")) {
            server.sent.clear()
            out.listFiles().orEmpty().forEach(File::deleteRecursively)
            server.answers["POST /voice_tokens"] = HttpAnswer(status, """{"error":"no","why":"$why",${FakeBackend.OFFER}}""")
            for (record in talks(HaikuStream(), "civic--words", "civic--adapter")) assertContains(record.trouble.orEmpty(), "the backend refused voice keys: $why ($status)")
            assertContains(File(out, "civic--words/over.txt").readText(), why)
            assertEquals(1, server.count(FakeBackend.REGISTER))
            assertEquals(1, server.count("POST /voice_tokens"))
            assertEquals(1, server.count("DELETE /install"))
            assertEquals(setOf(FakeBackend.REGISTER, "POST /voice_tokens", "DELETE /install"), server.asked())
        }
    }

    @Test
    fun aTalkStopsWhenTheBackendGivesNoAnthropicToken() = runBlocking {
        server.answers["POST /voice_tokens"] = HttpAnswer(201, FakeBackend.KEYS_WITHOUT_ANTHROPIC)
        assertContains(talks(HaikuStream(), "civic").single().trouble.orEmpty(), "the backend gave no Anthropic token")
        assertEquals(1, server.count("DELETE /install"))
    }

    @Test
    fun aPhoneThatTheBackendNoLongerKnowsNeverRegistersAgain() = runBlocking {
        server.answers["POST /voice_tokens"] = HttpAnswer(401, "")
        assertContains(talks(HaikuStream(), "civic").single().trouble.orEmpty(), "(401)")
        assertEquals(1, server.count(FakeBackend.REGISTER))
        assertEquals(1, server.count("DELETE /install"))
    }

    @Test
    fun aRefusedRegistrationEndsTheRunAndDeletesThePhonesBeforeIt() = runBlocking {
        val refusing = Backend({ if (it.url.endsWith("/installs") && server.count(FakeBackend.REGISTER) == 1) HttpAnswer(429, "") else server.send(it) }, backend.url)
        val refused = assertFailsWith<IllegalStateException> { talks(HaikuStream(), "accord", "civic", "outback", backend = refusing) }
        assertContains(refused.message.orEmpty(), "no pretend phone for civic")
        assertEquals(setOf(FakeBackend.REGISTER, "DELETE /install"), server.asked())
        assertEquals(emptyList(), tokenFiles())
    }

    @Test
    fun aCancelledRunStillDeletesItsPhones() = runBlocking {
        val talking = CompletableDeferred<Unit>()
        val run = launch(Dispatchers.Default) {
            PretendPhones(out, backend, HaikuStream(), secrets).during(listOf("civic")) {
                talking.complete(Unit)
                awaitCancellation()
            }
        }
        talking.await()
        assertEquals(listOf("civic.install-token"), tokenFiles())
        run.cancelAndJoin()
        assertEquals(1, server.count("DELETE /install"))
        assertEquals(emptyList(), tokenFiles())
    }

    @Test
    fun aPhoneThatCouldNotBeDeletedKeepsItsTokenForALaterCleanup() = runBlocking {
        server.answers["DELETE /install"] = HttpAnswer(503, "")
        talks(HaikuStream(HaikuStream.says("A misfire.")), "civic")
        assertEquals("install-token-1", File(out, "civic.install-token").readText())

        server.answers["DELETE /install"] = HttpAnswer(204, "")
        server.sent.clear()
        InstallTokenFiles(out).deleteInstalls(backend.removal)
        assertEquals(listOf<String?>("install-token-1"), server.tokensOf("DELETE /install"))
        assertEquals(setOf("DELETE /install"), server.asked())
        assertEquals(emptyList(), tokenFiles())
    }

    @Test
    fun aRunThatNeedsTooManyPhonesRegistersNone() = runBlocking {
        val names = (0..PretendPhones.MOST_PHONES).map { "car$it" }
        val refused = assertFailsWith<IllegalArgumentException> { PretendPhones(out, backend, HaikuStream(), secrets).during(names) { } }
        assertContains(refused.message.orEmpty(), "at most ${PretendPhones.MOST_PHONES}")
        assertEquals(0, server.sent.size)
    }

    @Test
    fun aPhoneCallsNothingButItsKeysAndItsConsults() = runBlocking {
        val calls = PretendPhoneCalls(server)
        for (path in listOf("app_checks", "usage/turns", "call_transcripts", "voice_talk", "feedback", "diagnosis_outcomes")) {
            assertFailsWith<IllegalStateException> { calls.send(HttpRequest(HttpMethod.Post, "${backend.url}/$path")) }
        }
        assertEquals(0, server.sent.size)
    }

    @Test
    fun aTalkWithADeeperLookRunsOverRealHttpAndLeaksNoToken() = runBlocking {
        MockWebServer().use { http ->
            http.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val asked = HttpRequest(HttpMethod.entries.single { it.name.uppercase() == request.method }, request.path.orEmpty(), headers = request.headers.toMap(), json = request.body.readUtf8())
                    return runBlocking { server.send(asked) }.let { MockResponse().setResponseCode(it.status).setBody(it.body) }
                }
            }
            val haiku = HaikuStream(
                HaikuStream.says("Cylinder 2 misfires."),
                HaikuStream.looksDeeper("What is behind P0302?"),
                HaikuStream.says("It's most likely the coil."),
            )
            val local = Backend(OkHttpCalls(OkHttpClient()), http.url("/").toString())
            val run = async { talks(haiku, "civic", turns = 2, backend = local) }
            waitFor(File(out, "civic/otto-1.txt"))
            assertEquals("install-token-1", File(out, "civic.install-token").readText())
            WholeFile.write(File(out, "civic/owner-2.txt"), "Can you take a deeper look?")
            assertNull(run.await().single().trouble)
        }
        assertContains(File(out, "civic/otto-2.txt").readText(), "It's most likely the coil.")
        val look = Json.parseToJsonElement(File(out, "civic.json").readText()).jsonObject.getValue("consults").jsonArray.single().jsonObject
        assertEquals("The coil on cylinder 2.", look.text("answer"))
        assertEquals(listOf<String?>("install-token-1"), server.tokensOf("POST /consults"))
        assertEquals(setOf(FakeBackend.REGISTER, "POST /voice_tokens", "POST /consults", "DELETE /install"), server.asked())
        assertEquals(NanoUsd.ofUsd(0.17) + NanoUsd(3 * (1000 * 100L + 100 * 500L)), meter.spent)
        assertEquals(emptyList(), tokenFiles())
        out.walk().filter(File::isFile).forEach { file -> tokens.forEach { assertFalse(it in file.readText(), file.name) } }
        assertEquals(tokens.map { "[secret]" }, tokens.map(secrets::hide))
    }
}
