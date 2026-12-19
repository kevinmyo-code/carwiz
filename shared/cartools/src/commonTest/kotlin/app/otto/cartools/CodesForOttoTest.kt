package app.otto.cartools

import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.voice.CarCode
import kotlin.test.Test
import kotlin.test.assertEquals

class CodesForOttoTest {
    private val misfire = DtcCode.parse("P0301")!!
    private val catalyst = DtcCode.parse("P0420")!!

    @Test
    fun aCodeSeenOnlyAsPendingIsMarkedPendingOnly() {
        val scan = CarScan(
            vin = Reading.NotRead.NoData,
            stored = Reading.Read(listOf(catalyst)),
            pending = Reading.Read(listOf(misfire, catalyst)),
            permanent = Reading.Read(emptyList()),
            readiness = Reading.NotRead.NoData,
            odometer = null,
        )
        assertEquals(
            listOf(
                CarCode("P0420", "Catalyst System Efficiency Below Threshold Bank 1"),
                CarCode("P0301", "Cylinder 1 Misfire Detected", pendingOnly = true),
            ),
            scan.codesForOtto(null),
        )
    }
}
