package app.otto.voice.gemini

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.jsonPrimitive

class SseEventsTest {
    @Test
    fun aDataLineCarriesOneJsonEvent() {
        assertEquals("1", SseEvents.event("data: {\"n\": 1}")?.getValue("n")?.jsonPrimitive?.content)
        assertEquals("2", SseEvents.event("data:{\"n\": 2}")?.getValue("n")?.jsonPrimitive?.content)
    }

    @Test
    fun blankLinesCommentsAndTheDoneMarkerCarryNoEvent() {
        assertNull(SseEvents.event(""))
        assertNull(SseEvents.event(": keep-alive"))
        assertNull(SseEvents.event("data: [DONE]"))
        assertNull(SseEvents.event("event: message"))
    }
}
