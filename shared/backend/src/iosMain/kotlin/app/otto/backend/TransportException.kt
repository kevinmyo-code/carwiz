package app.otto.backend

actual open class TransportException actual constructor(message: String?, cause: Throwable?) : Exception(message, cause)
