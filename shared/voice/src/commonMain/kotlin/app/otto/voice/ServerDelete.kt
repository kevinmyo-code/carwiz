package app.otto.voice

import kotlin.time.Instant

sealed interface ServerDelete {
    data class OneCall(val started: Instant) : ServerDelete

    data object EveryCall : ServerDelete
}

internal fun List<ServerDelete>.queued(next: ServerDelete): List<ServerDelete> = when {
    next == ServerDelete.EveryCall -> listOf(ServerDelete.EveryCall)
    ServerDelete.EveryCall in this || next in this -> this
    else -> this + next
}
