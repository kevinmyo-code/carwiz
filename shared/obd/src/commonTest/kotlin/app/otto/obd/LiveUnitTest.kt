package app.otto.obd

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals

class LiveUnitTest {
    private fun shown(pid: LivePid, units: Units, value: Double): Pair<String, Double> =
        pid.unit.shownIn(units).let { it.symbol to it.of(value) }

    @Test
    fun speedIsShownInMilesPerHourInTheUsAndKilometresPerHourElsewhere() {
        assertEquals("mph", shown(LivePid.VehicleSpeed, Units.UsCustomary, 50.0).first)
        assertEquals(31.0686, shown(LivePid.VehicleSpeed, Units.UsCustomary, 50.0).second, 1e-4)
        assertEquals("km/h" to 50.0, shown(LivePid.VehicleSpeed, Units.Metric, 50.0))
    }

    @Test
    fun temperaturesAreShownInFahrenheitInTheUsAndCelsiusElsewhere() {
        listOf(LivePid.CoolantTemperature, LivePid.IntakeAirTemperature).forEach { pid ->
            assertEquals("°F" to 194.0, shown(pid, Units.UsCustomary, 90.0), "$pid")
            assertEquals("°C" to 90.0, shown(pid, Units.Metric, 90.0), "$pid")
        }
    }

    @Test
    fun aValueWithNoRegionalUnitIsShownTheSameEverywhere() {
        Units.entries.forEach { units ->
            assertEquals("rpm" to 1726.0, shown(LivePid.EngineSpeed, units, 1726.0))
            assertEquals("g/s" to 4.0, shown(LivePid.MassAirFlow, units, 4.0))
            assertEquals("%" to 80.0, shown(LivePid.FuelLevel, units, 80.0))
        }
    }

    @Test
    fun eachUnitKeepsItsDecimalsInBothRegions() {
        Units.entries.forEach { units ->
            assertEquals(0, LivePid.VehicleSpeed.unit.shownIn(units).decimals)
            assertEquals(0, LivePid.CoolantTemperature.unit.shownIn(units).decimals)
            assertEquals(2, LivePid.ControlModuleVoltage.unit.shownIn(units).decimals)
        }
    }
}
