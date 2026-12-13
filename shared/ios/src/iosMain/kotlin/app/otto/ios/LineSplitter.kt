package app.otto.ios

internal class LineSplitter {
    private var carried = ByteArray(0)

    fun feed(bytes: ByteArray): List<String> {
        val all = carried + bytes
        val lines = mutableListOf<String>()
        var start = 0
        for (at in all.indices) {
            if (all[at] != NEWLINE) continue
            lines += all.decodeToString(start, at).removeSuffix("\r")
            start = at + 1
        }
        carried = all.copyOfRange(start, all.size)
        return lines
    }

    fun rest(): String? = carried.takeIf { it.isNotEmpty() }?.decodeToString()?.removeSuffix("\r").also { carried = ByteArray(0) }

    private companion object {
        const val NEWLINE = '\n'.code.toByte()
    }
}
