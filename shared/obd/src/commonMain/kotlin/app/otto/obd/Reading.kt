package app.otto.obd

sealed interface Reading<out T> {
    data class Read<out T>(val value: T) : Reading<T>

    sealed interface NotRead : Reading<Nothing> {
        data object NoData : NotRead
        data object Rejected : NotRead
        data object TimedOut : NotRead
        data object Garbled : NotRead
        data object ProtocolUnknown : NotRead
        data object NotAsked : NotRead
        data class AdapterError(val message: String) : NotRead
    }
}


internal inline fun <T, R> Reading<T>.decode(transform: (T) -> R?): Reading<R> = when (this) {
    is Reading.Read -> transform(value)?.let { Reading.Read(it) } ?: Reading.NotRead.Garbled
    is Reading.NotRead -> this
}
