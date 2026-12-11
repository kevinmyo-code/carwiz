package app.otto.obd

enum class Monitor {
    Misfire,
    FuelSystem,
    Components,
    Catalyst,
    HeatedCatalyst,
    EvaporativeSystem,
    SecondaryAirSystem,
    OxygenSensor,
    OxygenSensorHeater,
    EgrSystem,
    NmhcCatalyst,
    NoxAftertreatment,
    BoostPressure,
    ExhaustGasSensor,
    ParticulateFilter,
    EgrVvtSystem,
}

enum class MonitorState { Complete, Incomplete }

data class Readiness(
    val checkEngineLightOn: Boolean,
    val storedCodeCount: Int,
    val monitors: Map<Monitor, MonitorState>,
)

private const val READINESS_LENGTH = 6
private const val COMPRESSION_IGNITION_BIT = 3
private const val INCOMPLETE_OFFSET = 4
private const val CHECK_ENGINE_LIGHT_BIT = 7
private const val CODE_COUNT_MASK = 0x7F

private val continuousMonitors = listOf(Monitor.Misfire, Monitor.FuelSystem, Monitor.Components)

private val sparkMonitors = listOf(
    Monitor.Catalyst,
    Monitor.HeatedCatalyst,
    Monitor.EvaporativeSystem,
    Monitor.SecondaryAirSystem,
    null,
    Monitor.OxygenSensor,
    Monitor.OxygenSensorHeater,
    Monitor.EgrSystem,
)

private val dieselMonitors = listOf(
    Monitor.NmhcCatalyst,
    Monitor.NoxAftertreatment,
    null,
    Monitor.BoostPressure,
    null,
    Monitor.ExhaustGasSensor,
    Monitor.ParticulateFilter,
    Monitor.EgrVvtSystem,
)

internal fun readinessOf(messages: List<List<Int>>): Readiness? {
    val readings = messages.filter { it.size >= READINESS_LENGTH }.map { unitReadiness(it.subList(2, READINESS_LENGTH)) }
    if (readings.isEmpty()) return null
    return Readiness(
        checkEngineLightOn = readings.any { it.checkEngineLightOn },
        storedCodeCount = readings.sumOf { it.storedCodeCount },
        monitors = readings.flatMap { it.monitors.entries }
            .groupBy({ it.key }, { it.value })
            .mapValues { (_, states) -> if (MonitorState.Incomplete in states) MonitorState.Incomplete else MonitorState.Complete },
    )
}

private fun unitReadiness(bytes: List<Int>): Readiness {
    val (a, b, c, d) = bytes
    val monitors = buildMap {
        continuousMonitors.forEachIndexed { bit, monitor ->
            if (b.bit(bit)) put(monitor, stateOf(incomplete = b.bit(bit + INCOMPLETE_OFFSET)))
        }
        val nonContinuous = if (b.bit(COMPRESSION_IGNITION_BIT)) dieselMonitors else sparkMonitors
        nonContinuous.forEachIndexed { bit, monitor ->
            if (monitor != null && c.bit(bit)) put(monitor, stateOf(incomplete = d.bit(bit)))
        }
    }
    return Readiness(a.bit(CHECK_ENGINE_LIGHT_BIT), a and CODE_COUNT_MASK, monitors)
}

private fun Int.bit(index: Int): Boolean = (this shr index) and 1 == 1

private fun stateOf(incomplete: Boolean): MonitorState = if (incomplete) MonitorState.Incomplete else MonitorState.Complete
