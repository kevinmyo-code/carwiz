package app.otto.anthropic

class ServerSentEvents {
    private var carried = ByteArray(0)

    fun feed(bytes: ByteArray): List<ByteArray> {
        carried += bytes
        val events = mutableListOf<ByteArray>()
        var eventAt = 0
        var lineAt = 0
        for (at in carried.indices) {
            if (carried[at] != LINE_FEED) continue
            if (at == lineAt || (at == lineAt + 1 && carried[lineAt] == CARRIAGE_RETURN)) {
                if (lineAt > eventAt) events += carried.copyOfRange(eventAt, lineAt)
                eventAt = at + 1
            }
            lineAt = at + 1
        }
        carried = carried.copyOfRange(eventAt, carried.size)
        return events
    }

    companion object {
        private const val LINE_FEED = '\n'.code.toByte()
        private const val CARRIAGE_RETURN = '\r'.code.toByte()
        private const val DATA = "data:"

        fun data(event: ByteArray): String =
            event.decodeToString().lineSequence().filter { it.startsWith(DATA) }.joinToString("\n") { it.removePrefix(DATA).removePrefix(" ") }
    }
}
