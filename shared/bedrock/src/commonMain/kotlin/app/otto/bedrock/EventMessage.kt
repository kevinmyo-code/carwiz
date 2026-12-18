package app.otto.bedrock

class EventMessage(val headers: Map<String, String>, val payload: ByteArray) {
    val messageType: String? get() = headers[MESSAGE_TYPE]

    val eventType: String? get() = headers[EVENT_TYPE]

    val exceptionType: String? get() = headers[EXCEPTION_TYPE]

    companion object {
        const val MESSAGE_TYPE = ":message-type"
        const val EVENT_TYPE = ":event-type"
        const val EXCEPTION_TYPE = ":exception-type"
        const val ERROR_CODE = ":error-code"
        const val ERROR_MESSAGE = ":error-message"
    }
}
