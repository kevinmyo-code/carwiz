package app.otto.garage

import app.otto.model.Units
import app.otto.obd.LivePid
import kotlin.test.Test
import kotlin.test.assertEquals

class DriveFigureTest {
    @Test
    fun aFigureFollowsTheUnitSetting() {
        assertEquals(DriveFigure("90", "°C"), driveFigure(LivePid.CoolantTemperature, 90.0, Units.Metric))
        assertEquals(DriveFigure("194", "°F"), driveFigure(LivePid.CoolantTemperature, 90.0, Units.UsCustomary))
    }

    @Test
    fun aReadingHasTheShortNameOfTheLiveDataScreenWithACapital() {
        assertEquals("Coolant", readingName(LivePid.CoolantTemperature))
        assertEquals("Long trim, bank 1", readingName(LivePid.LongTermFuelTrimBank1))
    }
}
