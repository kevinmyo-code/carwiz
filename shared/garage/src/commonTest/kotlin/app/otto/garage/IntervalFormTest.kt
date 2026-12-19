package app.otto.garage

import app.otto.model.Miles
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IntervalFormTest {
    private fun read(every: String, orEvery: String, units: Units = Units.UsCustomary) = IntervalForm(every, orEvery).read(units)

    private fun ready(miles: Int?, months: Int?) = IntervalFormRead.Ready(checkNotNull(ServiceInterval.of(miles?.let(::Miles), months)))

    @Test
    fun milesWithCommasAndMonthsReadAsAnInterval() {
        assertEquals(ready(5_000, 6), read(" 5,000 ", "6"))
    }

    @Test
    fun eitherFieldMayBeLeftEmpty() {
        assertEquals(ready(7_500, null), read("7500", ""))
        assertEquals(ready(null, 12), read(" ", "12"))
    }

    @Test
    fun bothFieldsEmptyIsAnEmptyInterval() {
        assertEquals(IntervalFormRead.Empty, read("", " "))
    }

    @Test
    fun aFieldThatDoesNotReadOrIsOutOfRangeIsNamed() {
        assertEquals(IntervalFormRead.Wrong(setOf(IntervalField.Every)), read("5k", "6"))
        assertEquals(IntervalFormRead.Wrong(setOf(IntervalField.Every)), read("99", ""))
        assertEquals(IntervalFormRead.Wrong(setOf(IntervalField.OrEvery)), read("", "121"))
        assertEquals(IntervalFormRead.Wrong(setOf(IntervalField.Every, IntervalField.OrEvery)), read("100,001", "0"))
    }

    @Test
    fun theDistanceIsTypedInThePhonesUnit() {
        assertEquals(ready(5_000, null), read("8,047", "", Units.Metric))
        assertEquals(161..160_934, intervalDistances(Units.Metric))
        assertEquals(100..100_000, intervalDistances(Units.UsCustomary))
    }

    @Test
    fun theFormStartsFromTheCarsIntervalsAndReadsBackTheSame() {
        val log = MaintenanceLog().withIntervals(mapOf(ServiceItem.OilChange to checkNotNull(ServiceInterval.of(Miles(10_000), null))))
        for (units in Units.entries) {
            val forms = log.intervalForms(units)
            assertEquals(ServiceItem.entries.associateWith(log::interval), forms.intervals(units))
        }
        assertEquals(IntervalForm("10000", ""), log.intervalForms(Units.UsCustomary)[ServiceItem.OilChange])
        assertEquals(IntervalForm("6000", "6"), log.intervalForms(Units.UsCustomary)[ServiceItem.TireRotation])
    }

    @Test
    fun aScreenWithAnyItemThatDoesNotReadHasNoIntervals() {
        val forms = MaintenanceLog().intervalForms(Units.UsCustomary) + (ServiceItem.BrakePads to IntervalForm("", ""))
        assertNull(forms.intervals(Units.UsCustomary))
    }
}
