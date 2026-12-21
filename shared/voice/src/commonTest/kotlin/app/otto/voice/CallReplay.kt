package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

internal data class CallReplay(
    val events: List<Pair<Long, TurnEvent>>,
    val turns: List<RecordedTurn>,
    val audioHandedAtMs: List<Long>,
    val asked: List<Pair<Long, String>>,
    val marks: List<Pair<Long, TurnMark>>,
    val end: CallEnd,
)

internal data class CallEnd(val atMs: Long, val state: CallState, val busy: Boolean)

internal suspend fun TestScope.replay(call: RecordedCall): CallReplay {
    val clock = TestClock(testScheduler.timeSource)
    val marks = TimedMarks(clock)
    val finished = call.turns.filter { it.endedAtMs != null }
    val speechToText = FakeSpeechToText(clock, heard = finished.map { it.words }, warmUpMs = listOf(0), finalTextMs = finished.map { it.finalMs })
    val model = ReplayModel(clock, call.turns)
    val speechOut = ReplaySpeechOut(clock)
    val turns = ScriptedTurns(*call.events.toTypedArray(), openUntilMs = call.endsAtMs)
    val coordinator = CallCoordinator(ScriptedVoice(), turns, speechToText, model, speechOut, TurnTimer(testScheduler.timeSource, marks))
    val words = launch {
        for ((atMs, text) in call.wordsSoFar) {
            delay(atMs - clock.nowMs)
            speechToText.heardSoFar.emit(text)
        }
    }
    var end: CallEnd? = null
    launch {
        delay(call.endsAtMs - 1 - clock.nowMs)
        end = CallEnd(clock.nowMs, coordinator.state.value, busy = speechOut.playing || speechOut.writing || model.writing)
    }
    coordinator.call()
    words.cancel()
    return CallReplay(call.events, call.turns, speechOut.handedAtMs, model.asked, marks.marks, checkNotNull(end) { "${call.name} ended before its recorded end" })
}
