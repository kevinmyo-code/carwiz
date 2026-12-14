package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.CarSnapshot
import app.otto.voice.LiveBlock
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.Recall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TimeSource
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiAppTextTest {
    private val live = LiveBlock.of(LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList()))

    @Test
    fun whatTheAppNoticedAndRanGoesInTheUsersTurnAsTextWithNoToolCall() {
        val conversation = listOf(ModelMessage.UserSaid("Nothing popped up."), ModelMessage.AppRan("The app ran it."))
        val body = GeminiTextRequest.body(ModelRequest(CarSnapshot.NoCar, AdapterSeen.Never, "", conversation, live, TimeZone.UTC), Recall(emptyList(), emptyList()), emptyMap(), Units.UsCustomary)
        val last = body.getValue("contents").jsonArray.last().jsonObject
        assertEquals("user", last.getValue("role").jsonPrimitive.content)
        val texts = last.getValue("parts").jsonArray.map { it.jsonObject.getValue("text").jsonPrimitive.content }
        assertEquals(listOf("Nothing popped up.", live.text, "The app ran it."), texts.takeLast(3))
    }
}
