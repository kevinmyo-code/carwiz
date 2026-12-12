package app.otto.obd

import kotlin.jvm.JvmInline

@JvmInline
value class TestId(val id: Int) {
    val label: String get() = standardTests[id] ?: if (id >= FIRST_MAKER_TEST) "maker-defined test ${id.hexByte()}" else "test ${id.hexByte()}"

    internal companion object {
        const val MISFIRE_LAST_TEN_AVERAGE = 0x0B
        const val MISFIRE_THIS_DRIVE = 0x0C
        private const val FIRST_MAKER_TEST = 0x80
    }
}

private val standardTests = mapOf(
    0x01 to "rich to lean sensor threshold voltage",
    0x02 to "lean to rich sensor threshold voltage",
    0x03 to "low sensor voltage for switch time calculation",
    0x04 to "high sensor voltage for switch time calculation",
    0x05 to "rich to lean sensor switch time",
    0x06 to "lean to rich sensor switch time",
    0x07 to "minimum sensor voltage for the test cycle",
    0x08 to "maximum sensor voltage for the test cycle",
    0x09 to "time between sensor transitions",
    0x0A to "sensor period",
    TestId.MISFIRE_LAST_TEN_AVERAGE to "average misfire count over the last ten drive cycles",
    TestId.MISFIRE_THIS_DRIVE to "misfire count for the current or last drive cycle",
)
