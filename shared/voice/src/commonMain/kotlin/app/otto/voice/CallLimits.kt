package app.otto.voice

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

object CallLimits {
    val STILL_THERE_AFTER = 30.seconds
    val HANG_UP_AFTER = 60.seconds
    val LONGEST_CALL = 15.minutes
    val REPORT_TALK_EVERY = 30.seconds
}
