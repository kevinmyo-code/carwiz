package app.otto.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

val ASK_AGAIN_AFTER_NOT_KNOWN: Duration = 30.days

fun <T> Map<T, Instant>.stillNotKnown(item: T, now: Instant, askAgainAfter: Duration = ASK_AGAIN_AFTER_NOT_KNOWN): Boolean =
    get(item)?.let { said -> now - said <= askAgainAfter } ?: false
