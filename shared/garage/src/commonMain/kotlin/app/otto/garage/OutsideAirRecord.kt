package app.otto.garage

import app.otto.obd.OutsideAir
import kotlinx.serialization.Serializable

@Serializable
internal data class OutsideAirRecord(val celsius: Double? = null, val pressureKpa: Double? = null) {
    fun air() = OutsideAir(celsius, pressureKpa)

    companion object {
        fun of(air: OutsideAir) = OutsideAirRecord(air.celsius, air.pressureKpa)
    }
}
