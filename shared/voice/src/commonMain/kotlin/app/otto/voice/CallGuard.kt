package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalUuidApi::class)
class CallGuard(private val ledger: TalkLedger, private val zone: () -> TimeZone) {
    private val call = Uuid.random().toString()
    private var talked = Duration.ZERO
    private var reported = Duration.ZERO
    private var quiet = Duration.ZERO
    private var askedStillThere = false

    fun heard(activity: LineActivity, callTime: Duration): LineCheck {
        if (activity.talk) talked += WINDOW
        if (talked - reported >= CallLimits.REPORT_TALK_EVERY) report()
        if (activity.conversation) askedStillThere = false
        quiet = if (activity == LineActivity.Quiet) quiet + WINDOW else Duration.ZERO
        return if (activity == LineActivity.Quiet && callTime >= CallLimits.LONGEST_CALL) LineCheck.HangUp(Goodbye.LongCall) else idle()
    }

    fun goodbye(limit: DailyLimitReached): Goodbye = when (limit.limit) {
        UsageLimit.TodaysTalk -> limit.resetsAt?.let { Goodbye.OutOfMinutes(ResetHour.of(it, zone())) } ?: Goodbye.DailyLimit
        UsageLimit.TodaysKeys -> Goodbye.DailyLimit
        UsageLimit.ThisMonthsSpend -> Goodbye.OutOfMinutes(resetsAt = null)
    }

    fun ended() {
        if (talked > reported) report()
    }

    private fun idle(): LineCheck = when {
        askedStillThere && quiet >= CallLimits.HANG_UP_AFTER - CallLimits.STILL_THERE_AFTER -> LineCheck.HangUp(Goodbye.Idle)
        !askedStillThere && quiet >= CallLimits.STILL_THERE_AFTER -> askStillThere()
        else -> LineCheck.CarryOn
    }

    private fun askStillThere(): LineCheck {
        askedStillThere = true
        quiet = Duration.ZERO
        return LineCheck.AskStillThere
    }

    private fun report() {
        reported = talked
        ledger.talked(call, talked)
    }

    private companion object {
        val WINDOW = AudioWindow.MS.milliseconds
    }
}
