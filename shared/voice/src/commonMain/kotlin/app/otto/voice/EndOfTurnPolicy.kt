package app.otto.voice

internal class EndOfTurnPolicy(private val words: () -> WordsRead = { WordsRead.Unknown }) {
    sealed interface Action {
        data class StartActivity(val onsetWindows: Int) : Action

        data class RequestCheck(val checkId: Int) : Action

        data class Paused(val silenceMs: Int) : Action

        data object KeptTalking : Action

        data class EndActivity(val reason: TurnEndReason, val silenceMs: Int) : Action
    }

    private enum class Phase { Idle, Candidate, Speaking, Silence }

    private var phase = Phase.Idle
    private var smartAvailable = true
    private var candidateWindows = 0
    private var silenceMs = 0
    private var speechMs = 0
    private var shortMayWait = false
    private var hold = false
    private var anyResult = false
    private var finishAtMs: Int? = null
    private var extendedThisTurn = false
    private var checkId = 0
    private var inFlight: Int? = null
    private var paused = false

    val inActivity: Boolean get() = phase == Phase.Speaking || phase == Phase.Silence
    val speaking: Boolean get() = phase == Phase.Speaking

    fun hearsSilence(prob: Float): Boolean = when (phase) {
        Phase.Idle, Phase.Candidate -> false
        Phase.Speaking -> prob < END_PROB
        Phase.Silence -> prob < START_PROB
    }

    fun asksTheListenerAtThePause(prob: Float): Boolean = hearsSilence(prob) && silenceMs + AudioWindow.MS == EARLY_QUIET_MS

    fun asksTheListenerAboutTheCheck(id: Int, score: Float): Boolean =
        awaits(id) && score >= THRESHOLD && speechMs >= AGREE_SPEECH_MS

    fun onWindow(prob: Float, over: Float? = null): List<Action> = when (phase) {
        Phase.Idle -> if (prob >= START_PROB) {
            phase = Phase.Candidate
            candidateWindows = 1
            confirmIfLongEnough()
        } else {
            emptyList()
        }
        Phase.Candidate -> if (prob >= END_PROB) {
            candidateWindows++
            confirmIfLongEnough()
        } else {
            phase = Phase.Idle
            candidateWindows = 0
            emptyList()
        }
        Phase.Speaking -> if (hearsSilence(prob)) {
            phase = Phase.Silence
            silenceMs = 0
            advanceSilence(over)
        } else {
            speechMs += AudioWindow.MS
            emptyList()
        }
        Phase.Silence -> if (hearsSilence(prob)) {
            advanceSilence(over)
        } else {
            val hadPaused = paused
            speechMs += AudioWindow.MS
            resetSilence()
            phase = Phase.Speaking
            if (hadPaused) listOf(Action.KeptTalking) else emptyList()
        }
    }

    fun carrySpeech(windows: Int) {
        if (phase != Phase.Idle) return
        phase = Phase.Candidate
        candidateWindows = windows
    }

    fun micCut(): List<Action> {
        candidateWindows = 0
        if (inActivity) return end(TurnEndReason.Muted)
        phase = Phase.Idle
        return emptyList()
    }

    fun forceStart(): Action? {
        if (inActivity) return null
        phase = Phase.Speaking
        candidateWindows = 0
        speechMs = 0
        shortMayWait = false
        startTurn()
        return Action.StartActivity(0)
    }

    fun onCheckResult(id: Int, score: Float, over: Float? = null): List<Action> {
        if (!awaits(id)) return emptyList()
        inFlight = null
        val first = !anyResult
        anyResult = true
        val done = score >= THRESHOLD && listenerAgrees(over)
        val beforeBase = silenceMs < BASE_MS
        return when {
            done && beforeBase && (first || hold) -> finish(clear = first && clearlyDone(score))
            first && !done && beforeBase -> {
                hold = true
                listOf(request())
            }
            !hold -> emptyList()
            done -> end(TurnEndReason.Extended)
            else -> listOf(request())
        }
    }

    fun onCheckFailed(id: Int): List<Action> {
        if (id == inFlight) inFlight = null
        smartAvailable = false
        if (phase == Phase.Silence && hold) {
            hold = false
            if (silenceMs >= BASE_MS) return end(TurnEndReason.Fallback)
        }
        return emptyList()
    }

    private fun confirmIfLongEnough(): List<Action> {
        if (candidateWindows * AudioWindow.MS < CONFIRM_MS) return emptyList()
        phase = Phase.Speaking
        val onset = candidateWindows
        candidateWindows = 0
        speechMs = onset * AudioWindow.MS
        shortMayWait = true
        startTurn()
        return listOf(Action.StartActivity(onset))
    }

    private fun startTurn() {
        resetSilence()
        extendedThisTurn = false
    }

    private fun advanceSilence(over: Float?): List<Action> {
        val before = silenceMs
        silenceMs += AudioWindow.MS
        if (hold && before < BASE_MS && silenceMs >= BASE_MS) extendedThisTurn = true
        val out = mutableListOf<Action>()
        if (crossedGate(before)) out += request()
        if (!paused && pauseDue(over)) {
            paused = true
            out += Action.Paused(silenceMs)
        }
        silenceEnd()?.let { out += end(it) }
        return out
    }

    private fun awaits(id: Int): Boolean = id == inFlight && phase == Phase.Silence

    private fun pauseDue(over: Float?): Boolean = silenceMs >= QUIET_MS || over != null && over >= FLUSH_THRESHOLD

    private fun listenerAgrees(over: Float?): Boolean = over == null || over >= AGREE_THRESHOLD

    private fun finish(clear: Boolean): List<Action> {
        hold = false
        val at = when {
            clear -> EARLY_MS
            !clear && shortMayWait && speechMs < SHORT_SPEECH_MS -> SHORT_END_MS
            else -> FINISHED_MS
        }
        finishAtMs = at
        return finishedEnd(at)?.let(::end) ?: emptyList()
    }

    private fun clearlyDone(score: Float): Boolean =
        score >= EARLY_THRESHOLD || score >= EARLY_THRESHOLD_WORDS && speechMs >= SHORT_SPEECH_MS && words() == WordsRead.Finished

    private fun finishedEnd(at: Int): TurnEndReason? = when {
        silenceMs < at -> null
        words() != WordsRead.Open -> finishReason(at)
        silenceMs < BASE_MS -> null
        at >= BASE_MS -> finishReason(at)
        else -> TurnEndReason.OpenWords
    }

    private fun finishReason(at: Int) = when {
        at > FINISHED_MS -> TurnEndReason.Short
        at < FINISHED_MS -> TurnEndReason.Early
        else -> TurnEndReason.Finished
    }

    private fun silenceEnd(): TurnEndReason? {
        val at = finishAtMs
        return when {
            hold -> TurnEndReason.Cap.takeIf { silenceMs >= HOLD_CAP_MS }
            at != null -> finishedEnd(at)
            silenceMs < BASE_MS -> null
            extendedThisTurn -> TurnEndReason.Extended
            smartAvailable -> TurnEndReason.Base
            else -> TurnEndReason.Fallback
        }
    }

    private fun crossedGate(before: Int): Boolean {
        val crossed = before < GATE_MS && silenceMs >= GATE_MS
        return crossed && smartAvailable && inFlight == null && !anyResult
    }

    private fun request(): Action.RequestCheck {
        checkId++
        inFlight = checkId
        return Action.RequestCheck(checkId)
    }

    private fun end(reason: TurnEndReason): List<Action> {
        val action = Action.EndActivity(reason, silenceMs)
        phase = Phase.Idle
        resetSilence()
        extendedThisTurn = false
        return listOf(action)
    }

    private fun resetSilence() {
        silenceMs = 0
        hold = false
        finishAtMs = null
        anyResult = false
        inFlight = null
        paused = false
    }

    companion object {
        const val START_PROB = 0.5f
        const val END_PROB = 0.35f
        const val CONFIRM_MS = 200
        const val GATE_MS = 192
        const val BASE_MS = 700
        const val FINISHED_MS = 350
        const val HOLD_CAP_MS = 1_200
        const val THRESHOLD = 0.5f
        const val EARLY_THRESHOLD = 0.95f
        const val EARLY_THRESHOLD_WORDS = 0.80f
        const val QUIET_MS = GATE_MS
        const val EARLY_QUIET_MS = 64
        const val FLUSH_THRESHOLD = 0.1f
        const val AGREE_THRESHOLD = 0.08f
        const val AGREE_SPEECH_MS = 1_500
        const val EARLY_MS = 200
        const val SHORT_SPEECH_MS = 600
        const val SHORT_END_MS = 1_800
    }
}
