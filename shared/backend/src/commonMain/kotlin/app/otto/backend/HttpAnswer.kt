package app.otto.backend

class HttpAnswer private constructor(val status: Int, private val read: String?, private val unread: TransportException?) {
    constructor(status: Int, body: String) : this(status, body, null)

    val body: String get() = read ?: throw checkNotNull(unread)

    companion object {
        fun bodyUnread(status: Int, failure: TransportException) = HttpAnswer(status, null, failure)
    }
}
