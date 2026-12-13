package app.otto.voice.gemini

import app.otto.voice.ModelEvent
import kotlin.test.Test
import kotlin.test.assertEquals

class GeminiTextEventsTest {
    private fun callWith(args: String) = Fixtures.parse(
        """{"candidates": [{"content": {"parts": [{"functionCall": {"name": "save_car_details", "args": $args}}]}}]}""",
    )

    @Test
    fun aNullArgumentIsLeftOutRatherThanReadAsTheWordNull() {
        assertEquals(
            listOf(ModelEvent.ToolCall("save_car_details", mapOf("make" to "Subaru"))),
            GeminiTextEvents.of(callWith("""{"make": "Subaru", "model": null, "year": null}""")),
        )
    }

    @Test
    fun numbersAndYesNoArgumentsArriveAsTheirText() {
        assertEquals(
            listOf(ModelEvent.ToolCall("save_car_details", mapOf("year" to "2016", "electric_motor" to "true"))),
            GeminiTextEvents.of(callWith("""{"year": 2016, "electric_motor": true}""")),
        )
    }
}
