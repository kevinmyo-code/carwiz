package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

internal class CoordinatedCall(
    val scope: TestScope,
    turns: TurnDetection,
    reply: List<String> = listOf("You have ", "one code."),
    speechToTextWarmUpMs: List<Long> = listOf(500),
    modelTimeouts: Int = 0,
    modelRefusal: Exception? = null,
    driveRefusal: Exception? = null,
    speechToTextRefusal: Exception? = null,
    speechToTextWarmUpRefusal: Exception? = null,
    val voice: ScriptedVoice = ScriptedVoice(quiet(3_200)),
    sentenceAudio: Duration = Duration.ZERO,
    pickupStartsIn: Duration = Duration.ZERO,
    heard: List<String> = listOf("Any codes on my car?"),
    replyAudioPlays: Boolean = false,
    playingAfterFinishMs: Long = 0,
    failingSpeaks: Set<Int> = emptySet(),
    guard: CallGuard? = null,
) {
    val clock = TestClock(scope.testScheduler.timeSource)
    val marks = RecordedMarks()
    val timer = TurnTimer(scope.testScheduler.timeSource, marks)
    val speechToText = FakeSpeechToText(clock, heard = heard, warmUpMs = speechToTextWarmUpMs, warmUpRefusal = speechToTextWarmUpRefusal, turnRefusal = speechToTextRefusal, refusedFromTurn = 1)
    val answerer = FakeAnswerer(clock, reply, timeouts = modelTimeouts, refusal = modelRefusal, driveRefusal = driveRefusal, requested = timer::modelRequested)
    val speechOut = FakeSpeechOut(clock, sentenceAudio, pickupStartsIn, replyAudioPlays, playingAfterFinishMs, failingSpeaks)
    val coordinator = CallCoordinator(
        voice,
        turns,
        speechToText,
        answerer,
        speechOut,
        timer,
        guard = guard,
    )
}

internal abstract class CoordinatedCallTest {
    protected val aTurn = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    protected val twoTurns = ScriptedTurns(
        1_000L to TurnEvent.UserStarted(),
        2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        12_000L to TurnEvent.UserStarted(),
        13_000L to TurnEvent.UserFinished(TurnEndReason.Early),
    )

    protected fun user(text: String) = TranscriptLine(TranscriptLine.Who.User, text)

    protected fun otto(text: String) = TranscriptLine(TranscriptLine.Who.Otto, text)

    protected fun CoordinatedCall.transcriptAt(vararg atMs: Long): List<List<TranscriptLine>> {
        val seen = mutableListOf<List<TranscriptLine>>()
        scope.launch {
            for (at in atMs) {
                delay(at - clock.nowMs)
                seen += coordinator.transcript.value.untimed()
            }
        }
        return seen
    }

    protected fun CoordinatedCall.stateAt(vararg atMs: Long): List<CallState> {
        val seen = mutableListOf<CallState>()
        scope.launch {
            for (at in atMs) {
                delay(at - clock.nowMs)
                seen += coordinator.state.value
            }
        }
        return seen
    }

    protected fun CoordinatedCall.speechWindowsSent() = speechToText.sent.count { voice.probabilityOf(it) > 0.5f }
}
