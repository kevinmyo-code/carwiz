package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.MemoryId
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import app.otto.voice.Remembered
import app.otto.voice.noIssueRecords
import app.otto.voice.noLiveData
import app.otto.voice.scannedWithNothingMissing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiRecallEachTurnTest {
    private val gti = scannedWithNothingMissing("GTI", Instant.parse("2026-12-11T08:00:00Z"), Instant.parse("2026-12-11T09:30:00Z"), emptyList())
    private val oil = Recall.Known(
        listOf(Remembered.AboutUser(MemoryId("oil"), "Does their own oil changes", Instant.parse("2026-12-05T09:00:00Z"), setOf(Instant.parse("2026-12-05T09:00:00Z")))),
        emptyMap(),
        emptyList(),
    )
    private val asked = ModelRequest(gti, AdapterSeen.Before, noIssueRecords, listOf(ModelMessage.UserSaid("Any codes?")), noLiveData, TimeZone.UTC)

    @Test
    fun eachRequestSendsWhatMemoryHoldsWhenItIsSentSoAMidCallForgetReachesTheNextTurn() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        var held: Recall = oil
        model.warmUp { held }
        model.stream(asked).toList()
        held = Recall.Off
        model.stream(asked).toList()
        assertEquals(
            listOf(facts(oil), facts(Recall.Off)),
            stream.asked.map { (_, body) -> firstText(body) },
        )
    }

    private fun facts(recall: Recall) = OttoBrief.facts(gti, AdapterSeen.Before, noIssueRecords, recall, Units.UsCustomary, TimeZone.UTC)

    private fun firstText(body: JsonObject) =
        body.getValue("contents").jsonArray.first().jsonObject.getValue("parts").jsonArray.first().jsonObject.getValue("text").jsonPrimitive.content
}
