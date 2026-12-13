package app.otto.obd

import app.otto.model.Units

sealed interface MonitorTests {
    data object OlderProtocol : MonitorTests

    data object NoneSupported : MonitorTests

    data class Results(val results: Map<MonitorId, Reading<List<MonitorTest>>>) : MonitorTests {
        val misfires: List<CylinderMisfires>
            get() = results.mapNotNull { (monitor, reading) ->
                val cylinder = monitor.misfireCylinder ?: return@mapNotNull null
                val tests = (reading as? Reading.Read)?.value ?: return@mapNotNull null
                CylinderMisfires(cylinder, tests.count(TestId.MISFIRE_THIS_DRIVE), tests.count(TestId.MISFIRE_LAST_TEN_AVERAGE))
            }.sortedBy { it.cylinder }

        val systemTests: List<MonitorTest>
            get() = results.entries.filter { it.key.misfireCylinder == null }.sortedBy { it.key.id }
                .flatMap { (_, reading) -> (reading as? Reading.Read)?.value.orEmpty() }
    }
}

data class MonitorTest(
    val monitor: MonitorId,
    val test: TestId,
    val scale: TestScale,
    val value: Double,
    val lowest: Double?,
    val highest: Double?,
) {
    val passed: Boolean get() = (lowest == null || value >= lowest) && (highest == null || value <= highest)

    fun shownIn(units: Units): ShownTest {
        val shown = (scale as? TestScale.Known)?.unit?.shownIn(units)
        val of: (Double) -> Double = shown?.let { it::of } ?: { it }
        return ShownTest(shown?.symbol, of(value), lowest?.let(of), highest?.let(of))
    }
}

data class ShownTest(val unit: String?, val value: Double, val lowest: Double?, val highest: Double?)

data class CylinderMisfires(val cylinder: Int, val thisDrive: Int?, val lastTenAverage: Int?)

private fun List<MonitorTest>.count(test: Int): Int? = firstOrNull { it.test.id == test }?.value?.toInt()

internal const val TEST_SERVICE = 0x06
internal val monitorRanges: List<Int> = (0..0xE0 step 0x20).toList()
private const val RANGE_SIZE = 0x20
private const val RECORD_BYTES = 9

internal fun monitorsIn(supported: Set<Int>): List<MonitorId> = supported.filter { it % RANGE_SIZE != 0 }.sorted().map(::MonitorId)

internal fun testsIn(data: List<List<Int>>, monitor: MonitorId): List<MonitorTest>? {
    if (data.any { it.isEmpty() || it.size % RECORD_BYTES != 0 }) return null
    return data.flatMap { it.chunked(RECORD_BYTES) }.filter { it[0] == monitor.id }.map { testIn(it, monitor) }.ifEmpty { null }
}

private fun testIn(record: List<Int>, monitor: MonitorId): MonitorTest {
    val scaling = scalingOf(record[2])
    val used = scaling ?: rawCounts
    val (value, low, high) = listOf(3, 5, 7).map { 256 * record[it] + record[it + 1] }
    return MonitorTest(
        monitor = monitor,
        test = TestId(record[1]),
        scale = scaling?.let { TestScale.Known(record[2], it.unit) } ?: TestScale.Unknown(record[2]),
        value = used.valueOf(value),
        lowest = used.valueOf(low).takeUnless { used.isScaleEnd(low, low = true) },
        highest = used.valueOf(high).takeUnless { used.isScaleEnd(high, low = false) },
    )
}
