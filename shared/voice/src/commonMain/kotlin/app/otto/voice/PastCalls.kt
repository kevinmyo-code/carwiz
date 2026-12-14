package app.otto.voice

sealed interface PastCalls {
    data object Loading : PastCalls

    data class Kept(val calls: List<PastCall>, val serverDeletes: List<ServerDelete> = emptyList()) : PastCalls

    data object Unreadable : PastCalls
}
