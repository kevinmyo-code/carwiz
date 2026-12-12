package app.otto.obd

data class LiveSupport(val pids: Set<LivePid>, val oxygenSensors: OxygenSensorLayout)

private const val RANGE_SIZE = 0x20
private const val BITMAP_BYTES = 4
private const val BITS_PER_BYTE = 8

internal val liveRanges: List<Int> = (0..LivePid.entries.maxOf { it.pid } step RANGE_SIZE).toList()

internal fun supportedIn(messages: List<List<Int>>, range: Int): Set<Int>? {
    val bitmaps = messages.map { it.drop(2) }.filter { it.size >= BITMAP_BYTES }
    if (bitmaps.isEmpty()) return null
    return bitmaps.flatMap { bitmap ->
        (0 until BITMAP_BYTES * BITS_PER_BYTE).filter { index ->
            (bitmap[index / BITS_PER_BYTE] shr (BITS_PER_BYTE - 1 - index % BITS_PER_BYTE)) and 1 == 1
        }.map { range + 1 + it }
    }.toSet()
}
