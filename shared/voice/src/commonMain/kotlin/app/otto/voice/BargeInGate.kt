package app.otto.voice

internal class BargeInGate(private val timesUserSpoke: () -> Int = { 0 }) {
    var disabled = false
        private set

    private val levels = IntArray(MAX_LEARN)
    private var learned = 0
    private var seedFloor: Int? = null
    private var userGuardLeft = 0
    private var span = 0
    private val spanLevel = IntArray(SPAN_WINDOWS)
    private var spanPos = 0
    private var armed = false
    private var replyOpen = false
    private var lastFire: Fire? = null
    private var selfInterrupts = 0
    private var playedSinceSelfInterrupt = 0
    private var warmUpLeft = 0

    fun startWarmUp() {
        warmUpLeft = WARMUP_WINDOWS
    }

    fun onReplyStart() {
        learned = 0
        span = 0
        replyOpen = true
        judgeLastFire()
        armed = true
    }

    fun onReplyResumed() {
        if (!armed) judgeLastFire()
        armed = true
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

    fun firesOn(prob: Float, level: Int, playing: Boolean, turnOpen: Boolean, inEchoTail: Boolean = false): Boolean {
        if (userGuardLeft > 0) userGuardLeft--
        val audible = playing || inEchoTail
        val warmingUp = warmUpLeft > 0
        if (warmingUp && audible) warmUpLeft--
        if (lastFire?.speechFollows(prob, overEcho = !playing || level >= threshold()) == true) userGuardLeft = USER_GUARD_WINDOWS
        val listens = armed && if (turnOpen) playing else audible
        return listens && listen(prob, level, turnOpen, warmingUp, judged = playing)
    }

    private fun listen(prob: Float, level: Int, turnOpen: Boolean, warmingUp: Boolean, judged: Boolean): Boolean {
        val threshold = threshold()
        val qualifies = prob >= PROB && level >= threshold
        span = ((span shl 1) or (if (qualifies) 1 else 0)) and SPAN_MASK
        spanLevel[spanPos] = level
        spanPos = (spanPos + 1) % SPAN_WINDOWS
        if (judged && !qualifies && (userGuardLeft == 0 || prob < SPEECH_PROB)) learn(level)
        if (judged) forgetOnceOttoHasTalkedOn()
        if (span.countOneBits() < SUSTAIN_WINDOWS) return false
        if (!turnOpen) judgeLastFire()
        val fires = !warmingUp && !disabled
        if (fires) {
            fire(spanPeakLevel(), threshold, judged)
            armed = !turnOpen
        } else if (judged) {
            playedSinceSelfInterrupt = 0
        }
        span = 0
        return fires
    }

    private fun spanPeakLevel(): Int {
        var maxLevel = 0
        for (ago in 0 until SPAN_WINDOWS) {
            if (span and (1 shl ago) == 0) continue
            maxLevel = maxOf(maxLevel, spanLevel[(spanPos - 1 - ago + SPAN_WINDOWS) % SPAN_WINDOWS])
        }
        return maxLevel
    }

    private fun fire(maxLevel: Int, threshold: Int, judged: Boolean) {
        lastFire = if (judged) Fire(clearlyUser = maxLevel >= threshold * CLEARLY_USER_FACTOR, timesUserSpoke()) else null
        userGuardLeft = USER_GUARD_WINDOWS
    }

    private fun judgeLastFire() {
        val fire = lastFire ?: return
        lastFire = null
        if (fire.byUser(timesUserSpoke())) return
        playedSinceSelfInterrupt = 0
        if (++selfInterrupts >= MAX_SELF_INTERRUPTS) disabled = true
    }

    private fun forgetOnceOttoHasTalkedOn() {
        if (++playedSinceSelfInterrupt < FORGET_WINDOWS) return
        selfInterrupts = 0
        disabled = false
    }

    private fun learn(level: Int) {
        if (learned < MAX_LEARN) levels[learned++] = level
    }

    private fun percentile(): Int {
        val sorted = levels.copyOf(learned).also { it.sort() }
        return sorted[(ECHO_PERCENTILE * (sorted.size - 1)) / PERCENT]
    }

    private class Fire(private val clearlyUser: Boolean, private val userSpokeBefore: Int) {
        private var windowsLeft = VERDICT_MS / AudioWindow.MS
        private var speechAfterMs = 0

        fun speechFollows(prob: Float, overEcho: Boolean): Boolean {
            if (windowsLeft == 0) return false
            windowsLeft--
            if (prob < SPEECH_PROB || !overEcho) return false
            speechAfterMs += AudioWindow.MS
            return true
        }

        fun byUser(userSpoke: Int) = clearlyUser || speechAfterMs >= SELF_SPEECH_MS || userSpoke > userSpokeBefore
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
        const val FORGET_MS = 30_000
        const val FORGET_WINDOWS = FORGET_MS / AudioWindow.MS
        const val CLEARLY_USER_FACTOR = 2
        const val WARMUP_MS = 3_000
        const val WARMUP_WINDOWS = (WARMUP_MS + AudioWindow.MS - 1) / AudioWindow.MS
    }
}
