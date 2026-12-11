package app.otto.voice

internal class EndOfTurnPolicy(
    var smartAvailable: Boolean,
    private val answerExpected: () -> Boolean = { false },
    private val wordsFinished: () -> Boolean = { false },
) {
    sealed interface Action {
        data class StartActivity(val onsetWindows: Int) : Action

        data class RequestCheck(val checkId: Int, val silenceMs: Int) : Action

        data class EndActivity(
            val reason: TurnEndReason,
            val silenceMs: Int,
            val scores: List<Score>,
            val longestSilenceMs: Int = silenceMs,
            val earlyBar: Float? = null,
        ) : Action

        data class SpeechResumed(val afterSilenceMs: Int) : Action
    }

    data class Score(val score: Float, val askedAtMs: Int, val arrivedAtMs: Int)

    private enum class Phase { Idle, Candidate, Speaking, Silence }

    private var phase = Phase.Idle
    private var candidateWindows = 0
    private var silenceMs = 0
    private var speechMs = 0
    private var shortMayWait = false
    private var hold = false
    private var anyResult = false
    private var finishAtMs: Int? = null
    private var earlyBar: Float? = null
    private var extendedThisTurn = false
    private var longestSilenceMs = 0
    private var checkId = 0
    private var inFlight: Int? = null
    private var inFlightAskedAt = 0
    private val scores = mutableListOf<Score>()

    val inActivity: Boolean get() = phase == Phase.Speaking || phase == Phase.Silence

    fun onWindow(prob: Float): List<Action> = when (phase) {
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
        Phase.Speaking -> if (prob < END_PROB) {
            phase = Phase.Silence
            silenceMs = 0
            advanceSilence()
        } else {
            speechMs += WINDOW_MS
            emptyList()
        }
        Phase.Silence -> if (prob >= START_PROB) {
            val was = silenceMs
            speechMs += WINDOW_MS
            resetSilence()
            phase = Phase.Speaking
            listOf(Action.SpeechResumed(was))
        } else {
            advanceSilence()
        }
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

    fun onCheckResult(id: Int, score: Float): List<Action> {
        if (id != inFlight || phase != Phase.Silence) return emptyList()
        inFlight = null
        scores += Score(score, inFlightAskedAt, silenceMs)
        val first = !anyResult
        anyResult = true
        val done = score >= THRESHOLD
        val beforeBase = silenceMs < BASE_MS
        return when {
            done && beforeBase && (first || hold) -> finish(if (first) clearBar(score) else null)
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
        if (candidateWindows * WINDOW_MS < CONFIRM_MS) return emptyList()
        phase = Phase.Speaking
        val onset = candidateWindows
        candidateWindows = 0
        speechMs = onset * WINDOW_MS
        shortMayWait = !answerExpected()
        startTurn()
        return listOf(Action.StartActivity(onset))
    }

    private fun startTurn() {
        resetSilence()
        scores.clear()
        extendedThisTurn = false
        longestSilenceMs = 0
    }

    private fun advanceSilence(): List<Action> {
        val before = silenceMs
        silenceMs += WINDOW_MS
        if (silenceMs > longestSilenceMs) longestSilenceMs = silenceMs
        if (hold && before < BASE_MS && silenceMs >= BASE_MS) extendedThisTurn = true
        val out = mutableListOf<Action>()
        if (crossedGate(before)) out += request()
        silenceEnd()?.let { out += end(it) }
        return out
    }

    private fun clearBar(score: Float): Float? = when {
        score >= EARLY_THRESHOLD -> EARLY_THRESHOLD
        score >= EARLY_THRESHOLD_WORDS && speechMs >= SHORT_SPEECH_MS && wordsFinished() -> EARLY_THRESHOLD_WORDS
        else -> null
    }

    private fun finish(bar: Float?): List<Action> {
        hold = false
        val clear = bar != null
        val at = when {
            clear && silenceMs < FINISHED_MS -> EARLY_MS
            !clear && shortMayWait && speechMs < SHORT_SPEECH_MS -> SHORT_END_MS
            else -> FINISHED_MS
        }
        finishAtMs = at
        earlyBar = bar.takeIf { at == EARLY_MS }
        return if (silenceMs >= at) end(finishReason(at)) else emptyList()
    }

    private fun finishReason(at: Int) = when {
        at > FINISHED_MS -> TurnEndReason.Short
        at < FINISHED_MS -> TurnEndReason.Early
        else -> TurnEndReason.Finished
    }

    private fun silenceEnd(): TurnEndReason? {
        val at = finishAtMs
        return when {
            silenceMs >= CAP_MS -> TurnEndReason.Cap
            hold -> null
            at != null -> if (silenceMs >= at) finishReason(at) else null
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
        inFlightAskedAt = silenceMs
        return Action.RequestCheck(checkId, silenceMs)
    }

    private fun end(reason: TurnEndReason): List<Action> {
        val action = Action.EndActivity(
            reason,
            silenceMs,
            scores.toList(),
            maxOf(longestSilenceMs, silenceMs),
            earlyBar.takeIf { reason == TurnEndReason.Early },
        )
        phase = Phase.Idle
        resetSilence()
        extendedThisTurn = false
        longestSilenceMs = 0
        return listOf(action)
    }

    private fun resetSilence() {
        silenceMs = 0
        hold = false
        finishAtMs = null
        earlyBar = null
        anyResult = false
        inFlight = null
    }

    companion object {
        const val WINDOW_MS = 32
        const val START_PROB = 0.5f
        const val END_PROB = 0.35f
        const val CONFIRM_MS = 200
        const val GATE_MS = 192
        const val BASE_MS = 700
        const val FINISHED_MS = 500
        const val CAP_MS = 2_500
        const val THRESHOLD = 0.5f
        const val EARLY_THRESHOLD = 0.95f
        const val EARLY_THRESHOLD_WORDS = 0.80f
        const val EARLY_MS = 300
        const val SHORT_SPEECH_MS = 600
        const val SHORT_END_MS = 1_800
    }
}
