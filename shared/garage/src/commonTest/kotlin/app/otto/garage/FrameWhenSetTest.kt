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

class FrameWhenSetTest {
    private val p0420 = DtcCode.parse("P0420")!!
    private val p0171 = DtcCode.parse("P0171")!!

    private fun frame(code: DtcCode, rpm: Double) =
        FreezeFrame.Stored(code, mapOf(LivePid.EngineSpeed to Reading.Read(rpm)), OxygenSensorLayout.TwoBanksOfFour)

    private fun car(vararg scans: Scan) = SavedCar(CarId("car"), "Car", corollaVin, scans.toList())

    private fun scanWith(epochSeconds: Long, frame: Reading<FreezeFrame>?, vararg stored: String) =
        scan(epochSeconds, carScan(stored = codes(*stored)).copy(freezeFrame = frame))

    @Test
    fun eachCodeGetsTheFrameTheCarSavedWhenThatCodeSet() {
        val catalyst = frame(p0420, 2_100.0)
        val lean = frame(p0171, 800.0)
        val car = car(scanWith(10, Reading.Read(catalyst), "P0420"), scanWith(20, Reading.Read(lean), "P0420", "P0171"))
        assertEquals(catalyst, car.frameWhenSet(p0420))
        assertEquals(lean, car.frameWhenSet(p0171))
    }

    @Test
    fun aLaterScanWithNoFrameKeepsTheFrameFromWhenTheCodeSet() {
        val catalyst = frame(p0420, 2_100.0)
        val car = car(
            scanWith(10, Reading.Read(catalyst), "P0420"),
            scanWith(20, Reading.NotRead.TimedOut, "P0420", "P0171"),
            scanWith(30, null),
        )
        assertEquals(catalyst, car.frameWhenSet(p0420))
    }

    @Test
    fun theNewestFrameForACodeThatSetAgainWins() {
        val again = frame(p0420, 3_000.0)
        val car = car(scanWith(10, Reading.Read(frame(p0420, 2_100.0)), "P0420"), scanWith(20, null), scanWith(30, Reading.Read(again), "P0420"))
        assertEquals(again, car.frameWhenSet(p0420))
    }

    @Test
    fun aCodeNoFrameNamesHasNoFrame() {
        val car = car(scanWith(10, Reading.Read(frame(p0171, 800.0)), "P0420", "P0171"), scanWith(20, Reading.Read(FreezeFrame.NoneStored), "P0420"))
        assertNull(car.frameWhenSet(p0420))
    }
}
