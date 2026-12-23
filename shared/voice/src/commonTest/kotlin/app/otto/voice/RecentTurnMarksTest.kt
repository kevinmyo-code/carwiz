package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class RecentTurnMarksTest {
    private fun start() = TurnMark.TurnStart(CallState.Listening)

    private fun tool(n: Int) = TurnMark.ToolTime("tool_$n", n.milliseconds)

    @Test
    fun itKeepsTheMarkLinesOfTheLastFiveTurns() {
        val marks = RecentTurnMarks()
        marks.mark(TurnMark.Pickup(120.milliseconds))
        (1..6).forEach { n ->
            marks.mark(start())
            marks.mark(tool(n))
        }
        assertEquals(
            (2..6).map { n -> listOf("turn_start state=listening via=vad", "tool name=tool_$n ms=$n") },
            marks.lastTurns(),
        )
    }

    @Test
    fun marksBeforeTheFirstTurnStartAreATurnOfTheirOwn() {
        val marks = RecentTurnMarks()
        marks.mark(TurnMark.Pickup(120.milliseconds))
        marks.mark(start())
        assertEquals(listOf(listOf("pickup after_call_start_ms=120"), listOf("turn_start state=listening via=vad")), marks.lastTurns())
    }

    @Test
    fun aTypedTurnStartsATurnAndIsMarked() {
        val marks = RecentTurnMarks()
        val timer = TurnTimer(TestTimeSource(), marks)
        marks.mark(start())
        timer.typedTurnStarted()
        marks.mark(tool(1))
        assertEquals(listOf(listOf("turn_start state=listening via=vad"), listOf("typed_turn", "tool name=tool_1 ms=1")), marks.lastTurns())
    }

    @Test
    fun aTurnKeepsItsFirstHundredMarksEachCutToThreeHundredCharacters() {
        val marks = RecentTurnMarks()
        marks.mark(start())
        repeat(150) { marks.mark(TurnMark.TurnEndCheckFailed("x".repeat(400))) }
        val turn = marks.lastTurns().single()
        assertEquals(RecentTurnMarks.MARKS_PER_TURN, turn.size)
        assertEquals(RecentTurnMarks.MARK_CHARS, turn.last().length)
    }

    @Test
    fun aFailureKeepsOnlyTheNameOfWhatFailedSoNoHostOrMessageLeavesThePhone() {
        val marks = RecentTurnMarks()
        marks.mark(start())
        marks.mark(TurnMark.VendorFailed(VendorWait.ModelFirstToken, 240.milliseconds, "UnknownHostException: Unable to resolve host \"api.example.com\""))
        marks.mark(TurnMark.TurnEndCheckFailed("IOException: failed to connect to api.example.com/10.0.0.1"))
        marks.mark(TurnMark.TurnListenerFailed("OrtException: no file at /data/user/0/turn"))
        assertEquals(
            listOf("turn_start state=listening via=vad", "vendor_failed wait=model_first_token ms=240 cause=UnknownHostException", "turn_end_check_failed cause=IOException", "turn_listener_failed cause=OrtException"),
            marks.lastTurns().single(),
        )
    }
}
