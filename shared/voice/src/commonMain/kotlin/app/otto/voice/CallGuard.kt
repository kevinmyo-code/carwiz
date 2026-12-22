package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalUuidApi::class)
class CallGuard(private val ledger: TalkLedger, private val zone: () -> TimeZone, private val mic: () -> LineMic = { LineMic.Open }) {
    private val call = Uuid.random().toString()
    private var checkedAt = Duration.ZERO
    private var checkedMic = LineMic.Open
    private var talked = Duration.ZERO
    private var reported = Duration.ZERO
    private var quiet = Duration.ZERO
    private var askedStillThere = false

    suspend fun watch(callTime: () -> Duration, activity: () -> LineActivity, askStillThere: suspend () -> Unit) = coroutineScope {
        while (true) {
            delay(CHECK_EVERY)
            when (val check = check(callTime(), activity(), mic())) {
                LineCheck.CarryOn -> Unit
                LineCheck.AskStillThere -> launch { askStillThere() }
                is LineCheck.HangUp -> throw OttoHangsUp(check.goodbye)
            }
        }
    }

    fun goodbye(limit: DailyLimitReached): Goodbye = when (limit.limit) {
        UsageLimit.TodaysTalk -> limit.resetsAt?.let { Goodbye.OutOfMinutes(ResetHour.of(it, zone())) } ?: Goodbye.DailyLimit
        UsageLimit.TodaysKeys -> Goodbye.DailyLimit
        UsageLimit.ThisMonthsSpend -> Goodbye.OutOfMinutes(resetsAt = null)
    }

    fun ended() {
        if (talked > reported) report()
    }

    private fun check(callTime: Duration, activity: LineActivity, mic: LineMic): LineCheck {
        val passed = callTime - checkedAt
        checkedAt = callTime
        if (activity.talk) talked += passed
        if (talked - reported >= CallLimits.REPORT_TALK_EVERY) report()
        if (activity.conversation || mic != checkedMic) startQuietAgain()
        checkedMic = mic
        val limit = mic.quiet
        if (activity != LineActivity.Quiet || limit == null) {
            quiet = Duration.ZERO
            return LineCheck.CarryOn
        }
        quiet += passed
        return if (callTime >= CallLimits.LONGEST_CALL) LineCheck.HangUp(Goodbye.LongCall) else idle(limit)
    }

    private fun idle(limit: QuietLimit): LineCheck = when {
        askedStillThere && quiet >= limit.hangUpAfter - limit.stillThereAfter -> LineCheck.HangUp(Goodbye.Idle)
        !askedStillThere && quiet >= limit.stillThereAfter -> askStillThere()
        else -> LineCheck.CarryOn
    }

    private fun askStillThere(): LineCheck {
        startQuietAgain()
        askedStillThere = true
        return LineCheck.AskStillThere
    }

    private fun startQuietAgain() {
        askedStillThere = false
        quiet = Duration.ZERO
    }

    private fun report() {
        reported = talked
        ledger.talked(call, talked)
    }

    private companion object {
        val CHECK_EVERY = AudioWindow.MS.milliseconds
    }
}
