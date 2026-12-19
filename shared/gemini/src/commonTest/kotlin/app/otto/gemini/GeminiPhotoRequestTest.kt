package app.otto.gemini

import app.otto.voice.AdapterSeen
import app.otto.voice.CarCode
import app.otto.voice.ModelMessage
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.Recall
import app.otto.voicetest.askedAbout
import app.otto.voicetest.noLiveData
import app.otto.voicetest.scannedWithNothingMissing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiPhotoRequestTest {
    private val stream = FakeGeminiStream("text/reply.sse")
    private val model = GeminiLanguageModel(stream)
    private val gti = scannedWithNothingMissing("GTI", Instant.parse("2026-12-11T08:00:00Z"), Instant.parse("2026-12-11T09:30:00Z"), listOf(CarCode("P0420", "Catalyst efficiency below threshold")))
    private val recall = Recall.Known.Nothing
    private val tinyJpeg = Photo(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()), PhotoType.Jpeg)

    @Test
    fun aPhotoTurnGoesAsInlineImageDataInTheSameUserTurnAsTheCarFacts() = runTest {
        model.warmUp()
        val asked = askedAbout(gti, AdapterSeen.Before, listOf(ModelMessage.UserShowed(tinyJpeg)), recall = recall)
        model.stream(asked).toList()
        val body = stream.asked.single().second
        val brief = body.getValue("systemInstruction").jsonObject.getValue("parts").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content
        assertEquals(asked.brief.text, brief)
        assertTrue("say what you see, how sure you are, and what to do next" in brief)
        val turn = body.getValue("contents").jsonArray.single().jsonObject
        assertEquals("user", turn.getValue("role").jsonPrimitive.content)
        assertEquals(
            listOf(Fixtures.parse("""{"text": ${JsonPrimitive(asked.facts)}}"""), Fixtures.json("text/photo-part.json"), Fixtures.parse("""{"text": ${JsonPrimitive(noLiveData.text)}}""")),
            turn.getValue("parts").jsonArray.map { it.jsonObject },
        )
    }
}
