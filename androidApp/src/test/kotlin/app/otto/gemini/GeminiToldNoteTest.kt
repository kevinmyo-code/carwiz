package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.CarSnapshot
import app.otto.voice.LiveBlock
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.OttoBrief
import app.otto.voice.Recall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiToldNoteTest {
    private val save = ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "48200"))
    private val live = LiveBlock.of(LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList()))

    private fun response(answered: ModelMessage.ToolAnswered): JsonObject {
        val conversation = listOf(ModelMessage.UserSaid("It's at 48,200."), ModelMessage.ToolCalled(save), answered)
        val body = GeminiTextRequest.body(ModelRequest(CarSnapshot.NoCar, AdapterSeen.Never, "", conversation, live, TimeZone.UTC), Recall(emptyList(), emptyList()), emptyMap(), Units.UsCustomary)
        val parts = body.getValue("contents").jsonArray.flatMap { it.jsonObject.getValue("parts").jsonArray }.map { it.jsonObject }
        return parts.single { "functionResponse" in it }.getValue("functionResponse").jsonObject.getValue("response").jsonObject
    }

    @Test
    fun aLineTheAppAlreadySpokeGoesBackAsANoteBesideTheResult() {
        val response = response(ModelMessage.ToolAnswered("save_car_details", "Saved the odometer.", told = "Got it, 48,200 miles."))
        assertEquals("Saved the odometer.", response.getValue("result").jsonPrimitive.content)
        assertEquals(OttoBrief.alreadyTold("Got it, 48,200 miles."), response.getValue("note").jsonPrimitive.content)
        assertTrue("Got it, 48,200 miles." in OttoBrief.alreadyTold("Got it, 48,200 miles."))
    }

    @Test
    fun aToolAnswerTheAppDidNotSpeakCarriesNoNote() {
        assertEquals(setOf("result"), response(ModelMessage.ToolAnswered("save_car_details", "Saved the odometer.")).keys)
    }
}
