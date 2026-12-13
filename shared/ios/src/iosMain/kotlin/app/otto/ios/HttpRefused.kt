package app.otto.ios

class HttpRefused(val status: Int, val body: String) : Exception("the server answered $status")
