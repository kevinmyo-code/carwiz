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
    fun aPhoneInTheUnitedKingdomGetsMilesWithCelsius() {
        val units = unitsFor(Locale.UK)
        assertEquals(Units.Imperial, units)
        assertEquals("mi", units.distance.symbol)
        assertEquals("mph", units.speed.symbol)
        assertEquals("°C", units.temperature.symbol)
    }

    @Test
    fun theRegionPreferenceWinsOverTheLanguagesCountry() {
        assertEquals(Units.Imperial, unitsFor(Locale.forLanguageTag("en-US-u-rg-gbzzzz")))
        assertEquals(Units.UsCustomary, unitsFor(Locale.forLanguageTag("de-DE-u-rg-uszzzz")))
        assertEquals(Units.Metric, unitsFor(Locale.forLanguageTag("en-US-u-rg-dezzzz")))
    }

    @Test
    fun everyOtherRegionGetsMetricUnits() {
        assertEquals(Units.Metric, unitsFor(Locale.GERMANY))
        assertEquals(Units.Metric, unitsFor(Locale.forLanguageTag("en-AU")))
    }

    @Test
    fun aPhoneWithNoRegionGetsMetricUnits() {
        assertEquals(Units.Metric, unitsFor(Locale.ENGLISH))
    }
}
