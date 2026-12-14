package app.otto.obd

data class SinceCodesCleared(val warmUps: Reading<Int>, val kilometres: Reading<Int>)

internal enum class ClearedPid(val pid: Int, private val dataBytes: Int) {
    WarmUps(0x30, 1),
    Kilometres(0x31, 2),
    ;

    fun countIn(data: List<Int>): Int? = if (data.size < dataBytes) null else data.take(dataBytes).fold(0) { total, byte -> total * 256 + byte }
}

internal val sinceClearedRanges: List<Int> = (0..ClearedPid.entries.maxOf { it.pid } step RANGE_SIZE).toList()
