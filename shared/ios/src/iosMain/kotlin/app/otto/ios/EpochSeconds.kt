package app.otto.ios

import kotlin.time.Instant

internal fun epochSeconds(at: Instant): Double = at.toEpochMilliseconds() / MILLIS_PER_SECOND

private const val MILLIS_PER_SECOND = 1000.0
