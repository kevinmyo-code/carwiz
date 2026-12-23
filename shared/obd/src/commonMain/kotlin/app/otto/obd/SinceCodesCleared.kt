package app.otto.obd

data class SinceCodesCleared(val warmUps: Reading<ClearedCount>, val kilometres: Reading<ClearedCount>)

data class ClearedCount(val value: Int, val atLeast: Boolean)

internal enum class ClearedPid(val pid: Int, private val dataBytes: Int) {
    WarmUps(0x30, 1),
    Kilometres(0x31, 2),
    ;

    fun countIn(data: List<Int>): ClearedCount? {
        if (data.size < dataBytes) return null
        val bytes = data.take(dataBytes)
        return ClearedCount(bytes.fold(0) { total, byte -> total * 256 + byte }, atLeast = bytes.all { it == MAX_BYTE })
    }
}

internal fun List<ClearedCount>.oneToTrust(): ClearedCount? {
    val first = firstOrNull() ?: return null
    return if (first.atLeast) firstOrNull { !it.atLeast && it.value > 0 } ?: first else first
}

private const val MAX_BYTE = 0xFF

internal val sinceClearedRanges: List<Int> = (0..ClearedPid.entries.maxOf { it.pid } step RANGE_SIZE).toList()
