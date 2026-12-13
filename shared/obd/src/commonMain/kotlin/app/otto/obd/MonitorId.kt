package app.otto.obd

import kotlin.jvm.JvmInline

@JvmInline
value class MonitorId(val id: Int) {
    val label: String get() = monitorNames.firstOrNull { id in it.ids }?.let { it.label(id - it.ids.first + 1) } ?: "monitor ID ${id.hexByte()}"

    val misfireCylinder: Int? get() = (id - ALL_CYLINDERS).takeIf { id in CYLINDERS }

    val isMisfire: Boolean get() = id == ALL_CYLINDERS || id in CYLINDERS

    internal companion object {
        const val ALL_CYLINDERS = 0xA1
        val CYLINDERS = 0xA2..0xAD
    }
}

private class MonitorNames(val ids: IntRange, val label: (Int) -> String)

private const val SENSORS_PER_BANK = 4

private fun bankAndSensor(position: Int) = "bank ${(position - 1) / SENSORS_PER_BANK + 1} sensor ${(position - 1) % SENSORS_PER_BANK + 1}"

private fun one(id: Int, label: String) = MonitorNames(id..id) { label }

private val monitorNames = listOf(
    MonitorNames(0x01..0x10) { "oxygen sensor monitor ${bankAndSensor(it)}" },
    MonitorNames(0x21..0x24) { "catalyst monitor bank $it" },
    MonitorNames(0x31..0x34) { "EGR monitor bank $it" },
    MonitorNames(0x35..0x38) { "variable valve timing monitor bank $it" },
    one(0x39, "EVAP leak monitor, cap off or 0.150 inch leak"),
    one(0x3A, "EVAP leak monitor, 0.090 inch leak"),
    one(0x3B, "EVAP leak monitor, 0.040 inch leak"),
    one(0x3C, "EVAP leak monitor, 0.020 inch leak"),
    one(0x3D, "EVAP purge flow monitor"),
    MonitorNames(0x41..0x50) { "oxygen sensor heater monitor ${bankAndSensor(it)}" },
    MonitorNames(0x61..0x64) { "heated catalyst monitor bank $it" },
    MonitorNames(0x71..0x74) { "secondary air monitor $it" },
    MonitorNames(0x81..0x84) { "fuel system monitor bank $it" },
    MonitorNames(0x85..0x86) { "boost pressure control monitor bank $it" },
    MonitorNames(0x90..0x91) { "NOx absorber monitor bank $it" },
    MonitorNames(0x98..0x99) { "NOx catalyst monitor bank $it" },
    one(MonitorId.ALL_CYLINDERS, "misfire monitor, all cylinders"),
    MonitorNames(MonitorId.CYLINDERS) { "misfire monitor cylinder $it" },
    MonitorNames(0xB0..0xB1) { "particulate filter monitor bank $it" },
)
