package app.otto.voice

sealed interface AdapterSeen {
    data object Unknown : AdapterSeen

    data object Never : AdapterSeen

    data object Before : AdapterSeen

    data class ConnectedNow(val name: String?) : AdapterSeen
}
