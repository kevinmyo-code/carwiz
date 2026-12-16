package app.otto.gemini

import app.otto.voice.AdapterSeen
import app.otto.model.Units
import app.otto.voice.CarCode
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.BriefState
import app.otto.voice.OttoBrief
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.Recall
import app.otto.voice.VoiceLog
import app.otto.voice.scannedWithNothingMissing
import app.otto.voice.noIssueRecords
import app.otto.voice.noLiveData
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class GeminiPhotoRequestTest {
    private val server = MockWebServer().apply { start() }
    private val model = GeminiLanguageModel(OkHttpGeminiStream(OkHttpClient(), GeminiRoute.Direct("fake-key", server.url("/").toString()), VoiceLog {}), Units.UsCustomary)
    private val gti = scannedWithNothingMissing("GTI", Instant.parse("2026-12-11T08:00:00Z"), Instant.parse("2026-12-11T09:30:00Z"), listOf(CarCode("P0420", "Catalyst efficiency below threshold")))
    private val recall = Recall.Known.Nothing
    private val tinyJpeg = Photo(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()), PhotoType.Jpeg)

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun aPhotoTurnGoesAsInlineImageDataInTheSameUserTurnAsTheCarFacts() = runBlocking {
        server.enqueue(MockResponse())
        server.enqueue(MockResponse().setBody(Fixtures.text("text/reply.sse")))
        model.warmUp { recall }
        model.stream(ModelRequest(gti, AdapterSeen.Before, noIssueRecords, listOf(ModelMessage.UserShowed(tinyJpeg)), noLiveData, TimeZone.UTC)).toList()
        received()
        val body = Fixtures.parse(received().body.readUtf8())
        val brief = body.getValue("systemInstruction").jsonObject.getValue("parts").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content
        assertEquals(OttoBrief.compose(BriefState(gti, AdapterSeen.Before, Units.UsCustomary)).text, brief)
        assertTrue("say what you see, how sure you are, and what to do next" in brief)
        val turn = body.getValue("contents").jsonArray.single().jsonObject
        assertEquals("user", turn.getValue("role").jsonPrimitive.content)
        assertEquals(
            listOf(Fixtures.parse("""{"text": ${JsonPrimitive(OttoBrief.facts(gti, AdapterSeen.Before, noIssueRecords, recall, Units.UsCustomary, TimeZone.UTC))}}"""), Fixtures.json("text/photo-part.json"), Fixtures.parse("""{"text": ${JsonPrimitive(noLiveData.text)}}""")),
            turn.getValue("parts").jsonArray.map { it.jsonObject },
        )
    }

    private fun received() = checkNotNull(server.takeRequest(WAIT_S, TimeUnit.SECONDS)) { "no request reached the server" }

    private companion object {
        const val WAIT_S = 5L
    }
}
