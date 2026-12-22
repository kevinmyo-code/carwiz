package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

internal class InterruptedCall(private val scope: TestScope, pace: ReplyPace, private val plan: InterruptionPlan) {
    private val clock = TestClock(scope.testScheduler.timeSource)
    private val speechToText = FakeSpeechToText(
        clock,
        heard = listOf(ReplyPace.QUESTION) + plan.heard,
        turnRefusal = VendorFailure(VendorWait.SpeechToTextFinal, IllegalStateException("socket closed")).takeIf { plan.speechToTextDrops },
        refusedFromTurn = 1,
    )
    val answerer = FakeAnswerer(clock, emptyList(), replies = listOf(pace.reply, Interruption.FOLLOW_UP_ANSWER))
    val speechOut = FakeSpeechOut(clock, pace.audioMs.milliseconds, replyAudioPlays = true)
    private val coordinator = CallCoordinator(
        ScriptedVoice(),
        OnsetTurns(listOf(ReplyPace.FIRST_TURN) + plan.speech, endsAtMs = CALL_MS),
        speechToText,
        answerer,
        speechOut,
        TurnTimer(scope.testScheduler.timeSource, RecordedMarks()),
    )

    suspend fun run() {
        plan.interims.forEach { (atMs, words) -> at(atMs) { speechToText.heardSoFar.emit(words) } }
        plan.typedAtMs?.let { at(it) { coordinator.type(Interruption.FOLLOW_UP) } }
        plan.held?.let {
            at(it.first) { coordinator.hold() }
            at(it.last) { coordinator.resume() }
        }
        coordinator.call()
    }

    private fun at(atMs: Long, action: suspend () -> Unit) = scope.launch {
        delay(atMs - clock.nowMs)
        action()
    }

    private companion object {
        const val CALL_MS = 40_000L
    }
}
