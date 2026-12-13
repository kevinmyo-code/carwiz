package app.otto.ios

class HttpRefused(val status: Int) : Exception("the server answered $status")
