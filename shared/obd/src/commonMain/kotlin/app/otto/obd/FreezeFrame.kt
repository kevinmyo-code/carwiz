package app.otto.obd

import kotlin.time.Duration.Companion.seconds

sealed interface FreezeFrame {
    data object NoneStored : FreezeFrame

    data class Stored(
        val code: DtcCode,
        val values: Map<LivePid, Reading<Double>>,
        val oxygenSensors: OxygenSensorLayout,
    ) : FreezeFrame
}

internal const val FREEZE_FRAME_SERVICE = 0x02
internal const val FRAME_CAUSE_PID = 0x02
internal const val FIRST_FRAME = 0x00
private const val CODE_BYTES = 2
internal val FRAME_BUDGET = 8.seconds
internal const val FRAME_TIMEOUTS_AT_MOST = 2

internal fun frameRequest(pid: Int): List<Int> = listOf(FREEZE_FRAME_SERVICE, pid, FIRST_FRAME)

internal fun frameCausesIn(data: List<List<Int>>): List<DtcCode>? {
    val codes = data.filter { it.size >= CODE_BYTES }
    if (codes.isEmpty()) return null
    return codes.filter { it[0] != 0 || it[1] != 0 }.map { DtcCode.of(it[0], it[1]) }
}
