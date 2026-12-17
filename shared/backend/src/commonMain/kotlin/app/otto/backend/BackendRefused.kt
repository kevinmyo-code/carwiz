package app.otto.backend

class BackendRefused(what: String, cause: Throwable? = null) : TransportException(what, cause)
