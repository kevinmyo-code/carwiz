package app.otto.obd

sealed interface ClearReply {
    data object Accepted : ClearReply

    data object Refused : ClearReply

    data class NotAnswered(val why: Reading.NotRead) : ClearReply

    data object Moving : ClearReply

    data class SpeedUnknown(val why: Reading.NotRead) : ClearReply
}

internal const val CLEAR_SERVICE = 0x04

internal fun clearReply(lines: List<String>): ClearReply {
    val refused = answersIn(lines).messages.any { it.take(2) == listOf(NEGATIVE_RESPONSE, CLEAR_SERVICE) && it.getOrNull(2) != RESPONSE_PENDING }
    if (refused) return ClearReply.Refused
    return when (val reply = obdReply(lines, listOf(CLEAR_SERVICE))) {
        is Reading.Read -> ClearReply.Accepted
        is Reading.NotRead -> ClearReply.NotAnswered(reply)
    }
}
