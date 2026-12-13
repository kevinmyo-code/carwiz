package app.otto.garage

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val FIRST_WAIT = 5.seconds
private val LONGEST_WAIT = 2.minutes
private const val MOST_DOUBLINGS = 10

internal val SLEEP_AFTER_FAILING_FOR = 10.minutes

internal fun reconnectDelay(attempt: Int): Duration {
    val doublings = (attempt - 1).coerceIn(0, MOST_DOUBLINGS)
    return (FIRST_WAIT * (1 shl doublings)).coerceAtMost(LONGEST_WAIT)
}
