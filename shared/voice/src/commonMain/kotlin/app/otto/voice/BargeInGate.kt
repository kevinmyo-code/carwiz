package app.otto.voice

internal class BargeInGate {
    sealed interface Event {
        data class Fire(val prob: Float, val level: Int, val echoFloor: Int, val threshold: Int, val sustainMs: Int) : Event

        data class Verdict(
            val selfInterrupt: Boolean,
            val speechMsAfter: Int,
            val selfInterrupts: Int,
            val nowDisabled: Boolean,
        ) : Event

        data class Ignored(val level: Int, val threshold: Int) : Event
    }

    var disabled = false
        private set
    var selfInterrupts = 0
        private set

    private val levels = IntArray(MAX_LEARN)
    private var learned = 0
    private var seedFloor: Int? = null
    private var userGuardLeft = 0
    private var span = 0
    private val spanProb = FloatArray(SPAN_WINDOWS)
    private val spanLevel = IntArray(SPAN_WINDOWS)
    private var spanPos = 0
    private var armed = false
    private var replyOpen = false
    private var verdictWindowsLeft = 0
    private var speechAfterMs = 0
    private var fireLevel = 0
    private var fireThreshold = 0
    private var warmUpLeft = 0

    fun startWarmUp() {
        warmUpLeft = WARMUP_WINDOWS
    }

    fun onReplyStart() {
        learned = 0
        span = 0
        armed = !disabled
        replyOpen = true
    }

    fun onReplyEnd() {
        armed = false
        span = 0
        if (!replyOpen) return
        replyOpen = false
        if (learned >= LEARN_WINDOWS) seedFloor = percentile()
    }

    fun onUserTurnEnd() {
        userGuardLeft = USER_GUARD_WINDOWS
    }

    fun echoFloor(): Int = if (learned < LEARN_WINDOWS) seedFloor ?: DEFAULT_ECHO_FLOOR else percentile()

    fun threshold(): Int = maxOf(MIN_LEVEL, (echoFloor() * ECHO_MARGIN).toInt())

    fun onWindow(prob: Float, level: Int, playing: Boolean): Event? {
        if (userGuardLeft > 0) userGuardLeft--
        val warmingUp = warmUpLeft > 0
        if (warmingUp && playing) warmUpLeft--
        return when {
            verdictWindowsLeft > 0 -> watch(prob)
            !armed || !playing || disabled -> null
            else -> listen(prob, level, warmingUp)
        }
    }

    private fun listen(prob: Float, level: Int, warmingUp: Boolean): Event? {
        val threshold = threshold()
        val qualifies = prob >= PROB && level >= threshold
        span = ((span shl 1) or (if (qualifies) 1 else 0)) and SPAN_MASK
        spanProb[spanPos] = prob
        spanLevel[spanPos] = level
        spanPos = (spanPos + 1) % SPAN_WINDOWS
        if (!qualifies && (userGuardLeft == 0 || prob < SPEECH_PROB)) learn(level)
        val inSpan = span.countOneBits()
        if (inSpan < SUSTAIN_WINDOWS) return null
        val peak = spanPeak()
        return if (warmingUp) {
            span = 0
            Event.Ignored(peak.second, threshold)
        } else {
            fire(peak.first, peak.second, threshold, inSpan)
        }
    }

    private fun spanPeak(): Pair<Float, Int> {
        var maxProb = 0f
        var maxLevel = 0
        for (ago in 0 until SPAN_WINDOWS) {
            if (span and (1 shl ago) == 0) continue
            val i = (spanPos - 1 - ago + SPAN_WINDOWS) % SPAN_WINDOWS
            maxProb = maxOf(maxProb, spanProb[i])
            maxLevel = maxOf(maxLevel, spanLevel[i])
        }
        return maxProb to maxLevel
    }

    private fun fire(maxProb: Float, maxLevel: Int, threshold: Int, inSpan: Int): Event.Fire {
        val fire = Event.Fire(maxProb, maxLevel, echoFloor(), threshold, inSpan * AudioWindow.MS)
        fireLevel = maxLevel
        fireThreshold = threshold
        armed = false
        span = 0
        verdictWindowsLeft = VERDICT_MS / AudioWindow.MS
        speechAfterMs = 0
        userGuardLeft = USER_GUARD_WINDOWS
        return fire
    }

    private fun watch(prob: Float): Event? {
        if (prob >= SPEECH_PROB) {
            speechAfterMs += AudioWindow.MS
            userGuardLeft = USER_GUARD_WINDOWS
        }
        if (--verdictWindowsLeft > 0) return null
        val clearlyUser = fireLevel >= fireThreshold * CLEARLY_USER_FACTOR
        val self = speechAfterMs < SELF_SPEECH_MS && !clearlyUser
        if (self) selfInterrupts++
        if (!disabled && selfInterrupts >= MAX_SELF_INTERRUPTS) disabled = true
        return Event.Verdict(self, speechAfterMs, selfInterrupts, disabled)
    }

    private fun learn(level: Int) {
        if (learned < MAX_LEARN) levels[learned++] = level
    }

    private fun percentile(): Int {
        val sorted = levels.copyOf(learned).also { it.sort() }
        return sorted[(ECHO_PERCENTILE * (sorted.size - 1)) / PERCENT]
    }

    companion object {
        const val PROB = 0.8f
        const val SPEECH_PROB = 0.5f
        const val SUSTAIN_MS = 256
        const val SUSTAIN_WINDOWS = SUSTAIN_MS / AudioWindow.MS
        const val SPAN_WINDOWS = 16
        const val PRE_ROLL_WINDOWS = SPAN_WINDOWS + 1
        private const val SPAN_MASK = (1 shl SPAN_WINDOWS) - 1
        const val ECHO_MARGIN = 1.5f
        const val ECHO_PERCENTILE = 90
        private const val PERCENT = 100
        const val DEFAULT_ECHO_FLOOR = 12_000
        const val MIN_LEVEL = 3_000
        const val LEARN_WINDOWS = 10
        const val USER_GUARD_MS = 1_000
        const val USER_GUARD_WINDOWS = USER_GUARD_MS / AudioWindow.MS
        private const val MAX_LEARN = 2_000
        const val VERDICT_MS = 1_216
        const val SELF_SPEECH_MS = 160
        const val MAX_SELF_INTERRUPTS = 2
        const val CLEARLY_USER_FACTOR = 2
        const val WARMUP_MS = 3_000
        const val WARMUP_WINDOWS = (WARMUP_MS + AudioWindow.MS - 1) / AudioWindow.MS
    }
}
