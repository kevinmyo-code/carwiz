package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class FreezeFrameToolTest {
    private val readFrame = ModelEvent.ToolCall("read_freeze_frame", emptyMap())

    private suspend fun answer(frame: StoredFrame) = OttoTool.answer(readFrame, toolPorts(FakeCarReadings(frame = frame)), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    @Test
    fun theFrameNamesItsCodeAndGivesEachValueInItsUnitWithWhatItDoesNotHold() = runTest {
        val frame = StoredFrame.Frame(
            code = "P0301",
            meaning = "Cylinder 1 misfire detected",
            values = listOf(
                FrameValue("engine speed", "rpm", 0, Measured.Value(1726.0)),
                FrameValue("coolant temperature", "°F", 0, Measured.Value(181.4)),
                FrameValue("vehicle speed", "mph", 0, Measured.Failed("no data")),
            ),
            notInFrame = listOf("fuel level", "mass air flow"),
        )
        assertEquals(
            """
            Freeze frame saved when P0301 set (Cylinder 1 misfire detected):
            - engine speed: 1726 rpm
            - coolant temperature: 181 °F
            - vehicle speed: not read (no data)
            Not in this freeze frame: fuel level, mass air flow.
            These values are a snapshot from the moment the code set, read when the call started, not live values.
            """.trimIndent(),
            answer(frame),
        )
    }

    @Test
    fun aCodeWithNoKnownMeaningIsGivenAlone() = runTest {
        val answer = answer(StoredFrame.Frame("P1234", null, listOf(FrameValue("engine load", "%", 1, Measured.Value(20.0))), emptyList()))
        assertTrue(answer.startsWith("Freeze frame saved when P1234 set:\n- engine load: 20.0 %"), answer)
        assertTrue("Not in this freeze frame" !in answer)
    }

    @Test
    fun noFrameStoredIsSaidPlainlyAndIsNotAnEmptyFrame() = runTest {
        assertEquals(
            "When the call started, the car had no freeze frame stored. A car saves one only when a trouble code sets, and clearing the codes erases it.",
            answer(StoredFrame.NoneStored),
        )
    }

    @Test
    fun aFrameThatCouldNotBeReadSaysWhy() = runTest {
        assertEquals("The freeze frame was not read: the adapter is not connected.", answer(StoredFrame.Unavailable("the adapter is not connected")))
    }
}
