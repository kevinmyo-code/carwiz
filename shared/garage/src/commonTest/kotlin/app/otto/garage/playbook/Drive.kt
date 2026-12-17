package app.otto.garage.playbook

import app.otto.garage.CallLive
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class Drive(private val layout: OxygenSensorLayout = OxygenSensorLayout.Unknown, private val coolant: Double = 90.0) {
    private val sweeps = mutableListOf<Map<LivePid, Double>>()

    fun hold(
        seconds: Int,
        rpm: Double,
        speed: Double = 0.0,
        coolant: Double = this.coolant,
        values: (second: Int) -> Map<LivePid, Double> = { emptyMap() },
    ): Drive = apply {
        repeat(seconds) { second ->
            sweeps += mapOf(LivePid.EngineSpeed to rpm, LivePid.VehicleSpeed to speed, LivePid.CoolantTemperature to coolant) + values(second)
        }
    }

    fun live(supported: Set<LivePid> = sweeps.flatMap { it.keys }.toSet()): CallLive {
        val start = TestTimeSource().markNow()
        val samples = supported.associateWith { pid ->
            sweeps.mapIndexedNotNull { second, sweep -> sweep[pid]?.let { LiveSample(start + second.seconds, Reading.Read(it)) } }
        }
        return CallLive(LiveStatus.Sampling(supported), samples, layout)
    }
}

fun trims(bank1: Double, bank2: Double? = null): Map<LivePid, Double> = buildMap {
    put(LivePid.ShortTermFuelTrimBank1, 2.0)
    put(LivePid.LongTermFuelTrimBank1, bank1 - 2.0)
    if (bank2 != null) {
        put(LivePid.ShortTermFuelTrimBank2, -1.0)
        put(LivePid.LongTermFuelTrimBank2, bank2 + 1.0)
    }
}
