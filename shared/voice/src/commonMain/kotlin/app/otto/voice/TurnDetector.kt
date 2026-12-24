package app.otto.voice

import app.otto.voice.EndOfTurnPolicy.Action
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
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
    private val words: WordsSoFar = WordsSoFar(),
    listener: TurnListener? = null,
) : TurnDetection {
    private val overWatch = TurnOverWatch(listener, timer)

    private sealed interface Input {
        class Window(val window: AudioWindow, val afterMicGap: Boolean) : Input

        class Checked(val checkId: Int, val score: Float, val took: Duration) : Input

        class CheckFailed(val checkId: Int, val cause: String) : Input

        data object MicCut : Input
    }

    override fun events(windows: Flow<AudioWindow>, playing: () -> Boolean): Flow<TurnEvent> = channelFlow {
        val inputs = Channel<Input>(Channel.UNLIMITED)
        launch {
            var last: ComparableTimeMark? = null
            windows.collect {
                val afterMicGap = last?.let { previous -> it.capturedAt - previous > MIC_GAP } ?: false
                last = it.capturedAt
                inputs.send(Input.Window(it, afterMicGap))
            }
            inputs.close()
        }
        val cuts = launch { micCuts.collect { inputs.trySend(Input.MicCut) } }
        val turn = Turn(this, inputs)
        for (input in inputs) {
            when (input) {
                is Input.Window -> turn.hear(input.window, playing(), input.afterMicGap)
                is Input.Checked -> turn.checked(input.checkId, input.score, input.took)
                is Input.CheckFailed -> turn.checkFailed(input.checkId, input.cause)
                Input.MicCut -> turn.micCut()
            }
        }
        cuts.cancel()
    }

    private inner class Turn(private val out: ProducerScope<TurnEvent>, private val inputs: Channel<Input>) {
        private val policy = EndOfTurnPolicy(words::read)
        private val gate = BargeInGate(words::timesUserSpoke)
        private val recent = ArrayDeque<AudioWindow>()
        private val audio = mutableListOf<AudioWindow>()
        private var wasPlaying = false
        private var wasAudible = false
        private var heardReply = false
        private var lastPlayed: ComparableTimeMark? = null
        private var quiet: Duration? = null
        private var echoTailSpeech = 0
        private var echoTailPeak = 0
        private var echoTailAt = Duration.ZERO
        private var carried: EchoTailStart? = null
        private var bargeInOff = false
        private var overAtThePause: OverScore? = null
        private var heardUpTo: ComparableTimeMark? = null
        private var windowsUnderHisEcho = 0

        suspend fun hear(window: AudioWindow, playing: Boolean, afterMicGap: Boolean) {
            if (afterMicGap) forgetEchoTail()
            heardUpTo = window.capturedAt
            if (playing) lastPlayed = window.capturedAt
            val sincePlayed = lastPlayed?.let { window.capturedAt - it }
            quiet = sincePlayed
            val prob = voiceActivity.speechProbability(window)
            val level = peakLevel(window)
            val audible = sincePlayed != null && sincePlayed <= ECHO_TAIL
            followPlayback(playing, audible)
            if (policy.inActivity) overWatch.hear(window)
            remember(window)
            followEchoTailSpeech(prob, level, playing, audible)
            if (gate.firesOn(prob, level, playing, turnOpen = policy.inActivity, inEchoTail = audible && !playing)) {
                if (policy.inActivity) out.send(TurnEvent.BargeIn) else gateStart(overOtto = playing)
            }
            markBargeInSwitch()
            followHisEcho(level, playing)
            val usersProb = if (windowsUnderHisEcho >= WINDOWS_WITHOUT_THE_USER) 0f else prob
            val over = if (policy.asksTheListenerAtThePause(usersProb)) overWatch.score().also { overAtThePause = it } else null
            if (!audible || policy.inActivity) handle(policy.onWindow(usersProb, over?.score))
            if (policy.speaking) words.speechHeard()
            if (prob < EndOfTurnPolicy.END_PROB && !policy.inActivity) carried = null
        }

        suspend fun micCut() {
            forgetEchoTail()
            handle(policy.micCut())
            audio.clear()
            recent.clear()
            out.send(TurnEvent.MicCut)
        }

        suspend fun checked(checkId: Int, score: Float, took: Duration) {
            val over = if (policy.asksTheListenerAboutTheCheck(checkId, score)) overWatch.score()?.score else null
            timer.turnEndChecked(score, over, took)
            handle(policy.onCheckResult(checkId, score, over))
        }

        suspend fun checkFailed(checkId: Int, cause: String) {
            timer.turnEndCheckFailed(cause)
            handle(policy.onCheckFailed(checkId))
        }

        private suspend fun handle(actions: List<Action>) {
            for (action in actions) {
                when (action) {
                    is Action.StartActivity -> start(action.onsetWindows, TurnStartVia.Vad)
                    is Action.RequestCheck -> check(action.checkId)
                    is Action.Paused -> paused(action.silenceMs)
                    Action.KeptTalking -> out.send(TurnEvent.UserKeptTalking)
                    is Action.EndActivity -> finish(action)
                }
            }
        }

        private fun followPlayback(playing: Boolean, audible: Boolean) {
            when {
                audible && !wasAudible -> replyStarted()
                !audible && wasAudible -> gate.onReplyEnd()
                playing && !wasPlaying -> gate.onReplyResumed()
            }
            wasPlaying = playing
            wasAudible = audible
        }

        private fun replyStarted() {
            if (!heardReply) gate.startWarmUp()
            heardReply = true
            gate.onReplyStart()
        }

        private fun remember(window: AudioWindow) {
            if (policy.inActivity) audio += window
            recent.addLast(window)
            if (recent.size > MAX_PRE_ROLL_WINDOWS) recent.removeFirst()
        }

        private fun followEchoTailSpeech(prob: Float, level: Int, playing: Boolean, audible: Boolean) {
            val inTail = audible && !playing
            when {
                policy.inActivity -> echoTailSpeech = 0
                echoTailSpeech > 0 && !playing && prob >= EndOfTurnPolicy.END_PROB -> if (inTail) growEchoTailSpeech(level) else carryOrEndEchoTailSpeech()
                echoTailSpeech == 0 && inTail && prob >= EndOfTurnPolicy.START_PROB -> growEchoTailSpeech(level)
                else -> endEchoTailSpeech()
            }
        }

        private fun forgetEchoTail() {
            lastPlayed = null
            quiet = null
            echoTailSpeech = 0
            echoTailPeak = 0
            carried = null
        }

        private fun growEchoTailSpeech(level: Int) {
            if (echoTailSpeech == 0) {
                echoTailPeak = level
                echoTailAt = (checkNotNull(quiet) - AudioWindow.MS.milliseconds).coerceAtLeast(Duration.ZERO)
            }
            echoTailPeak = maxOf(echoTailPeak, level)
            echoTailSpeech++
        }

        private fun endEchoTailSpeech() {
            if (echoTailSpeech > 0) timer.echoTailSpeech(windowsMs(echoTailSpeech), echoTailAt, echoTailPeak, gate.echoFloor())
            echoTailSpeech = 0
        }

        private fun carryOrEndEchoTailSpeech() {
            if (echoTailPeak < gate.echoFloor()) return endEchoTailSpeech()
            carried = EchoTailStart(echoTailAt, echoTailPeak, gate.echoFloor())
            policy.carrySpeech(echoTailSpeech)
            echoTailSpeech = 0
        }

        private fun markBargeInSwitch() {
            if (gate.disabled == bargeInOff) return
            bargeInOff = gate.disabled
            timer.bargeInSwitched(on = !bargeInOff, gate.echoFloor())
        }

        private fun followHisEcho(level: Int, playing: Boolean) {
            windowsUnderHisEcho = if (playing && policy.inActivity && level < gate.threshold()) windowsUnderHisEcho + 1 else 0
        }

        private suspend fun gateStart(overOtto: Boolean) {
            if (overOtto) timer.bargeInHeard()
            policy.forceStart()?.let { start(BargeInGate.PRE_ROLL_WINDOWS, TurnStartVia.Gate, preRollWindows = maxOf(BargeInGate.PRE_ROLL_WINDOWS, echoTailSpeech + LEAD_IN_WINDOWS)) }
        }

        private suspend fun start(onsetWindows: Int, via: TurnStartVia, preRollWindows: Int = maxOf(BargeInGate.PRE_ROLL_WINDOWS, onsetWindows + LEAD_IN_WINDOWS)) {
            val fromEchoTail = carried.takeIf { via == TurnStartVia.Vad }
            echoTailSpeech = 0
            carried = null
            audio.clear()
            audio += recent.takeLast(onsetWindows + TURN_END_PRE_ROLL_WINDOWS)
            out.send(TurnEvent.UserStarted(preRollWindows, via, quiet, fromEchoTail))
            overWatch.startTurn(audio)
        }

        private fun check(checkId: Int) {
            val turnSoFar = audio.toList()
            val asked = timer.stopwatch()
            out.launch {
                val result = try {
                    val score = turnEndModel.finishedScore(turnSoFar)
                    Input.Checked(checkId, score, asked.elapsedNow())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Input.CheckFailed(checkId, VendorFailure.describe(e))
                }
                inputs.trySend(result)
            }
        }

        private suspend fun paused(silenceMs: Int) {
            val silence = silenceMs.milliseconds
            timer.userPaused(sinceLastWord(silence))
            overAtThePause?.let { timer.turnOver(it.score, silence, it.took) }
            out.send(TurnEvent.UserPaused)
        }

        private suspend fun finish(end: Action.EndActivity) {
            gate.onUserTurnEnd()
            val silence = end.silenceMs.milliseconds
            timer.turnEnded(end.reason, sinceLastWord(silence), silence)
            out.send(TurnEvent.UserFinished(end.reason))
        }

        private fun sinceLastWord(silence: Duration): Duration = silence + (heardUpTo?.elapsedNow() ?: Duration.ZERO)

        private fun windowsMs(windows: Int): Duration = (windows * AudioWindow.MS).milliseconds

        private fun peakLevel(window: AudioWindow): Int = window.pcm.maxOfOrNull { abs(it.toInt()) } ?: 0
    }

    companion object {
        const val ECHO_TAIL_MS = 640
        const val LEAD_IN_WINDOWS = 3
        private val MIC_GAP = 500.milliseconds
        private const val WINDOWS_WITHOUT_THE_USER = 3
        private val ECHO_TAIL = ECHO_TAIL_MS.milliseconds
        private const val ECHO_TAIL_WINDOWS = ECHO_TAIL_MS / AudioWindow.MS
        internal const val MAX_PRE_ROLL_WINDOWS = BargeInGate.PRE_ROLL_WINDOWS + ECHO_TAIL_WINDOWS
        private const val TURN_END_PRE_ROLL_MS = 200
        private const val TURN_END_PRE_ROLL_WINDOWS = (TURN_END_PRE_ROLL_MS + AudioWindow.MS - 1) / AudioWindow.MS
    }
}
