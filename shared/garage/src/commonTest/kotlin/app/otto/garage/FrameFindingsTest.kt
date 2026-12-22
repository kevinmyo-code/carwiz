package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals

class FrameFindingsTest {
    private val civic = CarId("civic")

    private fun stored(code: String, engineLoad: Reading<Double>) = Reading.Read(
        FreezeFrame.Stored(DtcCode.parse(code)!!, mapOf(LivePid.EngineLoad to engineLoad), OxygenSensorLayout.Unknown),
    )

    private fun scansAfterRefresh(first: Reading<FreezeFrame>, second: Reading<FreezeFrame>?): Int {
        val reads = carScan(vin = civicVin, stored = codes("P0420"))
        val garage = Garage().add(civic, "Civic", civicVin, listOf(scan(1_000, reads.copy(freezeFrame = first))))
        return garage.refresh(scan(2_000, reads.copy(freezeFrame = second)), onAdapter = null).car(civic)!!.scans.size
    }

    @Test
    fun framesThatDifferOnlyInTheirValuesAreTheSameFindings() {
        assertEquals(1, scansAfterRefresh(stored("P0420", Reading.Read(20.0)), stored("P0420", Reading.NotRead.NoData)))
    }

    @Test
    fun framesThatFailedForDifferentReasonsAreTheSameFindings() {
        assertEquals(1, scansAfterRefresh(Reading.NotRead.NoData, Reading.NotRead.AdapterError("CAN ERROR")))
    }

    @Test
    fun aRefreshThatCarriesTheLastFrameIsNotANewFinding() {
        assertEquals(1, scansAfterRefresh(stored("P0420", Reading.Read(20.0)), null))
    }

    @Test
    fun aFrameStoredByAnotherCodeIsANewFinding() {
        assertEquals(2, scansAfterRefresh(stored("P0420", Reading.Read(20.0)), stored("P0171", Reading.Read(20.0))))
    }

    @Test
    fun aFrameReadAfterOneThatFailedIsANewFinding() {
        assertEquals(2, scansAfterRefresh(Reading.NotRead.NoData, stored("P0420", Reading.Read(20.0))))
    }
}
