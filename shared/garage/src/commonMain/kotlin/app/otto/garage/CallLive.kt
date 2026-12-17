package app.otto.garage

import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration

data class LiveSample(val at: ComparableTimeMark, val reading: Reading<Double>)

sealed interface LiveStatus {
    data object NoCall : LiveStatus
    data object NoAdapter : LiveStatus
    data object Asking : LiveStatus
    data class CarSilent(val reason: Reading.NotRead) : LiveStatus
    data object NothingSupported : LiveStatus
    data class Sampling(val supported: Set<LivePid>) : LiveStatus
}

data class CallLive(
    val status: LiveStatus,
    val samples: Map<LivePid, List<LiveSample>>,
    val oxygenSensors: OxygenSensorLayout = OxygenSensorLayout.Unknown,
    val sweepTook: Duration = Duration.ZERO,
) {
    companion object {
        val Off = CallLive(LiveStatus.NoCall, emptyMap())
    }
}
