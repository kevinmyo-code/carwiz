package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ToolCallPiecesTest {
    private val pieces = ToolCallPieces()

    @Test
    fun inputThatArrivesInPiecesBecomesTextArgumentsWithoutTheNulls() {
        pieces.start(0, "summarize_live_data")
        assertTrue(pieces.add(0, "{\"sec"))
        assertTrue(pieces.add(0, "onds\": 30, \"fresh\": true, \"skip\": null, \"pids\": [\"rpm\"]}"))

        assertEquals(
            listOf(ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30", "fresh" to "true", "pids" to "[\"rpm\"]")), ModelEvent.Finished(ModelFinish.Stop)),
            pieces.finish(ModelFinish.Stop),
        )
    }

    @Test
    fun callsComeOutInBlockOrderAndACallWithNoInputHasNoArguments() {
        pieces.start(2, "read_freeze_frame")
        pieces.start(1, "find_obd_port")

        assertEquals(
            listOf(ModelEvent.ToolCall("find_obd_port", emptyMap()), ModelEvent.ToolCall("read_freeze_frame", emptyMap()), ModelEvent.Finished(ModelFinish.Stop)),
            pieces.finish(ModelFinish.Stop),
        )
    }

    @Test
    fun aCallThatCannotBeReadIsDroppedAsMalformedAndTheOthersStay() {
        pieces.start(0, "log_service")
        pieces.add(0, "{\"what\": ")
        pieces.start(1, "read_freeze_frame")
        pieces.start(2, "find_obd_port")
        pieces.add(2, "[]")

        assertEquals(listOf(ModelEvent.ToolCall("read_freeze_frame", emptyMap()), ModelEvent.Finished(ModelFinish.MalformedToolCall)), pieces.finish(ModelFinish.Stop))
    }

    @Test
    fun inputForABlockThatStartedNoCallIsNotTaken() {
        assertFalse(pieces.add(0, "{}"))
    }

    @Test
    fun aReplyWithoutCallsFinishesForItsOwnReason() {
        assertEquals(listOf<ModelEvent>(ModelEvent.Finished(ModelFinish.MaxTokens)), pieces.finish(ModelFinish.MaxTokens))
    }
}
