package app.otto.gemini

import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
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

    private fun finishedWith(reason: String) = Fixtures.parse(
        """{"candidates": [{"content": {"parts": [{"text": "Weighing the codes.", "thought": true}]}, "finishReason": "$reason"}]}""",
    )

    @Test
    fun aRoundCutOffByTheTokenLimitSaysSoAndKeepsItsThoughtsOut() {
        assertEquals(listOf(ModelEvent.Finished(ModelFinish.MaxTokens)), GeminiTextEvents.of(finishedWith("MAX_TOKENS")))
    }

    @Test
    fun eachFinishReasonBecomesItsDomainReason() {
        assertEquals(
            listOf(ModelFinish.Stop, ModelFinish.MalformedToolCall, ModelFinish.Blocked, ModelFinish.Other),
            listOf("STOP", "MALFORMED_FUNCTION_CALL", "SAFETY", "SOMETHING_NEW").map { GeminiTextEvents.of(finishedWith(it)).single() }
                .map { (it as ModelEvent.Finished).reason },
        )
    }

    @Test
    fun aChunkWithNoFinishReasonAddsNoFinish() {
        assertEquals(
            listOf(ModelEvent.Text("Still going.")),
            GeminiTextEvents.of(Fixtures.parse("""{"candidates": [{"content": {"parts": [{"text": "Still going."}]}}]}""")),
        )
    }
}
