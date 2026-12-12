package app.otto.settings

import app.otto.model.Units
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class RegionUnitsTest {
    @Test
    fun aPhoneInTheUnitedStatesGetsUsCustomaryUnits() {
        assertEquals(Units.UsCustomary, unitsFor(Locale.US))
    }

    @Test
    fun theRegionDecidesNotTheLanguage() {
        assertEquals(Units.UsCustomary, unitsFor(Locale.forLanguageTag("es-US")))
        assertEquals(Units.Metric, unitsFor(Locale.forLanguageTag("en-CA")))
    }

    @Test
    fun everyOtherRegionGetsMetricUnits() {
        assertEquals(Units.Metric, unitsFor(Locale.UK))
        assertEquals(Units.Metric, unitsFor(Locale.GERMANY))
        assertEquals(Units.Metric, unitsFor(Locale.forLanguageTag("en-AU")))
    }

    @Test
    fun aPhoneWithNoRegionGetsMetricUnits() {
        assertEquals(Units.Metric, unitsFor(Locale.ENGLISH))
    }
}
