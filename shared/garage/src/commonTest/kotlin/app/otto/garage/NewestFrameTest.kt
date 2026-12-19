package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NewestFrameTest {
    private val catalyst = FreezeFrame.Stored(DtcCode.parse("P0420")!!, mapOf(LivePid.EngineSpeed to Reading.Read(2150.0)), OxygenSensorLayout.Unknown)
    private val lean = FreezeFrame.Stored(DtcCode.parse("P0171")!!, mapOf(LivePid.EngineSpeed to Reading.Read(780.0)), OxygenSensorLayout.Unknown)

    private fun scanWith(epochSeconds: Long, frame: Reading<FreezeFrame>?) = scan(epochSeconds, carScan(stored = codes("P0420")).copy(freezeFrame = frame))

    private fun civic(vararg scans: Scan) = SavedCar(CarId("civic"), "Civic", civicVin, scans.toList())

    @Test
    fun aCarWithNoSavedFrameHasNone() {
        assertNull(civic().newestFrame())
        assertNull(civic(scanWith(1_000, null), scanWith(2_000, Reading.Read(FreezeFrame.NoneStored)), scanWith(3_000, Reading.NotRead.TimedOut)).newestFrame())
    }

    @Test
    fun theNewestFrameComesWithTheTimeOfTheScanThatReadIt() {
        val car = civic(scanWith(1_000, Reading.Read(lean)), scanWith(2_000, Reading.Read(catalyst)), scanWith(3_000, Reading.Read(catalyst)))
        assertEquals(NewestFrame(catalyst, at(2_000)), car.newestFrame())
    }

    @Test
    fun aLaterScanWithNoFrameKeepsTheLastSavedOne() {
        val car = civic(scanWith(1_000, Reading.Read(catalyst)), scanWith(2_000, Reading.NotRead.TimedOut), scanWith(3_000, null))
        assertEquals(NewestFrame(catalyst, at(1_000)), car.newestFrame())
    }

    @Test
    fun theSameFrameReadAgainAfterAGapCountsFromItsNewestRead() {
        val car = civic(scanWith(1_000, Reading.Read(catalyst)), scanWith(2_000, null), scanWith(3_000, Reading.Read(catalyst)))
        assertEquals(NewestFrame(catalyst, at(3_000)), car.newestFrame())
    }

    @Test
    fun theNewestFrameForACodeSkipsNewerFramesForOtherCodes() {
        val car = civic(scanWith(1_000, Reading.Read(lean)), scanWith(2_000, Reading.Read(lean)), scanWith(3_000, Reading.Read(catalyst)))
        assertEquals(NewestFrame(lean, at(1_000)), car.newestFrameFor(lean.code))
        assertEquals(NewestFrame(catalyst, at(3_000)), car.newestFrameFor(catalyst.code))
        assertNull(car.newestFrameFor(DtcCode.parse("P0300")!!))
    }
}
