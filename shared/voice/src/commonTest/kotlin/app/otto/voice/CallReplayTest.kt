package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

internal class CallReplayTest {
    @Test
    fun bargeInWhileWritingReplaysWithNoAnomaly() = replaysCleanly(bargeInWhileWritingCall)

    @Test
    fun longCallWithBargeInsReplaysWithNoAnomaly() = replaysCleanly(longCallWithBargeInsCall)

    @Test
    fun bargeInAfterTheReplyReplaysWithNoAnomaly() = replaysCleanly(bargeInAfterTheReplyCall)

    @Test
    fun audioHandedBeforeABargeInSettlesTalksOverTheUser() {
        val replay = bargeInAt1000(audioHandedAtMs = listOf(900, 1_200), marks = emptyList())
        assertEquals(listOf(CallAnomaly.TalkedOverBargeIn(bargeInAtMs = 1_000, audioAtMs = 1_200)), replay.anomalies())
    }

    @Test
    fun audioHandedAfterTheTurnIsLetGoIsAResumedReply() {
        val replay = bargeInAt1000(audioHandedAtMs = listOf(1_200), marks = listOf(1_100L to TurnMark.TurnLetGo(WordsMissing.NoWords)))
        assertEquals(emptyList(), replay.anomalies())
    }

    private fun replaysCleanly(call: RecordedCall) = runTest {
        val anomalies = replay(call).anomalies()
        assertTrue(anomalies.isEmpty(), "${call.name} replayed with anomalies:\n${anomalies.joinToString("\n")}")
    }

    private fun bargeInAt1000(audioHandedAtMs: List<Long>, marks: List<Pair<Long, TurnMark>>) = CallReplay(
        events = listOf(1_000L to TurnEvent.BargeIn, 1_000L to TurnEvent.UserStarted(via = TurnStartVia.Gate)),
        turns = emptyList(),
        audioHandedAtMs = audioHandedAtMs,
        asked = emptyList(),
        marks = marks,
        end = CallEnd(atMs = 5_000, state = CallState.Listening, busy = false),
    )
}
