package app.otto.garage

import app.otto.model.Miles
import app.otto.model.ServiceDue
import app.otto.model.ServiceItem
import kotlin.test.Test
import kotlin.test.assertEquals

class MaintenanceSummaryTest {
    private val oilOverdue = ServiceDue.Overdue(ServiceItem.OilChange, Miles(200), daysOver = null)
    private val tiresSoon = ServiceDue.DueSoon(ServiceItem.TireRotation, milesLeft = null, daysLeft = 12)
    private val brakesFine = ServiceDue.NotDue(ServiceItem.BrakePads, Miles(9_000), daysLeft = 300)
    private val tiresFine = ServiceDue.NotDue(ServiceItem.TireRotation, null, daysLeft = 90)

    @Test
    fun theMostUrgentLoggedItemComesFirstAndItemsWithNoRecordAreLeftOut() {
        assertEquals(listOf(oilOverdue, tiresSoon, brakesFine), listOf(brakesFine, ServiceDue.NoHistory(ServiceItem.OilChange), tiresSoon, oilOverdue).mostUrgentFirst())
        assertEquals(listOf(tiresFine, brakesFine), listOf(brakesFine, tiresFine).mostUrgentFirst())
    }

    @Test
    fun anItemWhoseMilesAreNotKnownComesAfterTheItemsOnTrackAndAMilesOnlyItemAfterTheDatedOnes() {
        val oilByMilesOnly = ServiceDue.NotDue(ServiceItem.OilChange, Miles(3_000), daysLeft = null)
        val padsNotKnown = ServiceDue.MilesNotKnown(ServiceItem.BrakePads)
        assertEquals(listOf(tiresFine, oilByMilesOnly, padsNotKnown), listOf(padsNotKnown, oilByMilesOnly, tiresFine).mostUrgentFirst())
    }

    @Test
    fun theSummaryCountsOverdueAndDueItemsAndNamesTheNextOne() {
        assertEquals(MaintenanceSummary.Logged(overdue = 1, dueSoon = 1, next = oilOverdue), listOf(brakesFine, tiresSoon, oilOverdue).summary())
        assertEquals(MaintenanceSummary.Logged(overdue = 0, dueSoon = 0, next = tiresFine), listOf(brakesFine, tiresFine).summary())
    }

    @Test
    fun aCarWithNoLoggedItemHasNoRecords() {
        assertEquals(MaintenanceSummary.NoRecords, ServiceItem.entries.map(ServiceDue::NoHistory).summary())
    }
}
