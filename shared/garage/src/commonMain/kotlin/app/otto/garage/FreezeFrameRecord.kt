package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface FreezeFrameRecord {
    fun frame(): FreezeFrame?

    @Serializable
    @SerialName("none")
    data object NoneStored : FreezeFrameRecord {
        override fun frame() = FreezeFrame.NoneStored
    }

    @Serializable
    @SerialName("stored")
    data class Stored(val code: String, val values: Map<String, ReadRecord<Double>>, val oxygenSensors: String) : FreezeFrameRecord {
        override fun frame(): FreezeFrame? {
            val parsed = values.entries.associate { (pid, value) ->
                (LivePid.entries.firstOrNull { it.name == pid } ?: return null) to value.reading { it }
            }
            val layout = OxygenSensorLayout.entries.firstOrNull { it.name == oxygenSensors } ?: return null
            return FreezeFrame.Stored(DtcCode.parse(code) ?: return null, parsed, layout)
        }
    }

    companion object {
        fun of(frame: FreezeFrame): FreezeFrameRecord = when (frame) {
            FreezeFrame.NoneStored -> NoneStored
            is FreezeFrame.Stored -> Stored(
                frame.code.value,
                frame.values.entries.associate { (pid, value) -> pid.name to ReadRecord.of(value) { it } },
                frame.oxygenSensors.name,
            )
        }
    }
}
