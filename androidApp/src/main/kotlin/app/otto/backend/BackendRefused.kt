package app.otto.backend

import java.io.IOException

class BackendRefused(what: String, cause: Throwable? = null) : IOException(what, cause)
