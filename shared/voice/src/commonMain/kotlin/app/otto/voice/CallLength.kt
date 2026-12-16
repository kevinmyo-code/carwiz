package app.otto.voice

import kotlin.time.Duration

sealed interface CallLength {
    val count: Long

    data class Minutes(override val count: Long) : CallLength

    data class Seconds(override val count: Long) : CallLength

    companion object {
        fun of(length: Duration): CallLength = if (length.inWholeMinutes > 0) Minutes(length.inWholeMinutes) else Seconds(length.inWholeSeconds)
    }
}
