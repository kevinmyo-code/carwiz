package app.otto.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

object LiveFreshness {
    private val AT_LEAST = 5.seconds
    private const val SWEEPS_BETWEEN_READS = 2

    fun lasts(sweepTook: Duration): Duration = AT_LEAST + sweepTook * SWEEPS_BETWEEN_READS

    fun isFresh(age: Duration, sweepTook: Duration): Boolean = age <= lasts(sweepTook)
}
