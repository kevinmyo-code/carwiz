package app.otto.obd

sealed interface Reading<out T> {
    data class Read<out T>(val value: T) : Reading<T>

    sealed interface NotRead : Reading<Nothing> {
        data object NoData : NotRead
        data object Rejected : NotRead
        data object TimedOut : NotRead
        data object Garbled : NotRead
        data class AdapterError(val message: String) : NotRead
    }
}

