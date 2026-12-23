package app.otto.cartools

import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class FreezeFramesTest {
    private fun notInFrame(vararg held: LivePid): List<String> {
        val frame = FreezeFrame.Stored(DtcCode.parse("P0171")!!, held.associateWith { Reading.Read(1.0) }, OxygenSensorLayout.TwoBanksOfFour)
        return storedFrame(frame, Units.UsCustomary, make = null).notInFrame
    }

    @Test
    fun aReadingWithTwoPidsIsNamedOnceWhenTheFrameHoldsNeither() {
        val names = notInFrame(LivePid.EngineSpeed)
        assertEquals(names.distinct(), names)
        assertContains(names, "oxygen sensor bank 1 sensor 1 lambda")
    }

    @Test
    fun aReadingTheFrameHoldsThroughEitherOfItsPidsIsNotNamedAsMissing() {
        listOf(LivePid.WidebandSensor1, LivePid.WidebandCurrentSensor1).forEach { pid ->
            val names = notInFrame(pid)
            assertFalse("oxygen sensor bank 1 sensor 1 lambda" in names, "$pid $names")
            assertContains(names, "oxygen sensor bank 1 sensor 2 lambda")
        }
    }
}
