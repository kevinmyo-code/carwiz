package app.otto.ios

import app.otto.backend.TransportException

class TransportFailed(what: String) : TransportException(what, null)
