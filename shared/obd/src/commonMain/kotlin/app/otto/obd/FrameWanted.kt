package app.otto.obd

import app.otto.model.Vin

fun interface FrameWanted {
    suspend fun wanted(vin: Reading<Vin>, stored: List<DtcCode>): Boolean

    companion object {
        val Always = FrameWanted { _, _ -> true }
    }
}
