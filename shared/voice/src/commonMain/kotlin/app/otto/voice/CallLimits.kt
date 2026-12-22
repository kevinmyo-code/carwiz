package app.otto.voice

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

object CallLimits {
    val STILL_THERE_AFTER = 30.seconds
    val HANG_UP_AFTER = 60.seconds
    val MIC_OFF_STILL_THERE_AFTER = 4.minutes
    val MIC_OFF_HANG_UP_AFTER = 5.minutes
    val LONGEST_CALL = 15.minutes
    val REPORT_TALK_EVERY = 30.seconds
}
