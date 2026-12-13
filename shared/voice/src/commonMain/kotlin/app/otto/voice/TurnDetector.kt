package app.otto.voice

import app.otto.voice.EndOfTurnPolicy.Action
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

class TurnDetector(
    private val voiceActivity: VoiceActivity,
    private val turnEndModel: TurnEndModel,
    private val timer: TurnTimer,
    private val micCuts: Flow<Unit> = emptyFlow(),
) : TurnDetection {
    private sealed interface Input {
        class Window(val window: AudioWindow) : Input

        class Checked(val checkId: Int, val score: Float) : Input

        class CheckFailed(val checkId: Int, val cause: String) : Input

        data object MicCut : Input
    }

    override fun events(windows: Flow<AudioWindow>, playing: () -> Boolean): Flow<TurnEvent> = channelFlow {
        val inputs = Channel<Input>(Channel.UNLIMITED)
        launch {
            windows.collect { inputs.send(Input.Window(it)) }
            inputs.close()
        }
        val cuts = launch { micCuts.collect { inputs.trySend(Input.MicCut) } }
        val turn = Turn(this, inputs)
        for (input in inputs) {
            when (input) {
                is Input.Window -> turn.hear(input.window, playing())
                is Input.Checked -> turn.checked(input.checkId, input.score)
                is Input.CheckFailed -> turn.checkFailed(input.checkId, input.cause)
                Input.MicCut -> turn.micCut()
            }
        }
        cuts.cancel()
    }

    private inner class Turn(private val out: ProducerScope<TurnEvent>, private val inputs: Channel<Input>) {
        private val policy = EndOfTurnPolicy()
        private val gate = BargeInGate()
        private val recent = ArrayDeque<AudioWindow>()
        private val audio = mutableListOf<AudioWindow>()
        private var wasPlaying = false
        private var heardReply = false

        suspend fun hear(window: AudioWindow, playing: Boolean) {
            val prob = voiceActivity.speechProbability(window)
            followPlayback(playing)
            remember(window)
            if (gate.firesOn(prob, peakLevel(window), playing)) bargeIn()
            if (!playing || policy.inActivity) handle(policy.onWindow(prob))
        }

        suspend fun micCut() {
            handle(policy.micCut())
            audio.clear()
            recent.clear()
            out.send(TurnEvent.MicCut)
        }

        suspend fun checked(checkId: Int, score: Float) = handle(policy.onCheckResult(checkId, score))

        suspend fun checkFailed(checkId: Int, cause: String) {
            timer.turnEndCheckFailed(cause)
            handle(policy.onCheckFailed(checkId))
        }

        private suspend fun handle(actions: List<Action>) {
            for (action in actions) {
                when (action) {
                    is Action.StartActivity -> start(action.onsetWindows)
                    is Action.RequestCheck -> check(action.checkId)
                    is Action.EndActivity -> finish(action)
                }
            }
        }

        private fun followPlayback(playing: Boolean) {
            if (playing == wasPlaying) return
            wasPlaying = playing
            if (!playing) return gate.onReplyEnd()
            if (!heardReply) gate.startWarmUp()
            heardReply = true
            gate.onReplyStart()
        }

        private fun remember(window: AudioWindow) {
            if (policy.inActivity) audio += window
            recent.addLast(window)
            if (recent.size > BargeInGate.PRE_ROLL_WINDOWS) recent.removeFirst()
        }

        private suspend fun bargeIn() {
            timer.bargeInHeard()
            out.send(TurnEvent.BargeIn)
            policy.forceStart()?.let { start(BargeInGate.PRE_ROLL_WINDOWS) }
        }

        private suspend fun start(onsetWindows: Int) {
            audio.clear()
            audio += recent.takeLast(onsetWindows + TURN_END_PRE_ROLL_WINDOWS)
            out.send(TurnEvent.UserStarted)
        }

        private fun check(checkId: Int) {
            val turnSoFar = audio.toList()
            out.launch {
                val result = try {
                    Input.Checked(checkId, turnEndModel.finishedScore(turnSoFar))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Input.CheckFailed(checkId, VendorFailure.describe(e))
                }
                inputs.trySend(result)
            }
        }

        private suspend fun finish(end: Action.EndActivity) {
            gate.onUserTurnEnd()
            timer.turnEnded(end.reason, end.silenceMs.milliseconds)
            out.send(TurnEvent.UserFinished(end.reason))
        }

        private fun peakLevel(window: AudioWindow): Int = window.pcm.maxOfOrNull { abs(it.toInt()) } ?: 0
    }

    private companion object {
        const val TURN_END_PRE_ROLL_MS = 200
        const val TURN_END_PRE_ROLL_WINDOWS = (TURN_END_PRE_ROLL_MS + AudioWindow.MS - 1) / AudioWindow.MS
    }
}
