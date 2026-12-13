package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PortTableTest {
    private val golf = CheckedPort("Volkswagen", "Golf GTI", 2015..2021, "left of the steering column, above the hood release", "checked in the car")
    private val table = PortTable(listOf(golf))

    @Test
    fun aCarMatchesOnMakeAndModelIgnoringCaseAndSpacesWithinTheYears() {
        assertEquals(golf, table.find("VOLKSWAGEN", " golf gti ", 2015))
        assertEquals(golf, table.find("volkswagen", "Golf GTI", 2021))
    }

    @Test
    fun anotherYearOrModelIsNotInTheTable() {
        assertNull(table.find("Volkswagen", "Golf GTI", 2014))
        assertNull(table.find("Volkswagen", "Golf GTI", 2022))
        assertNull(table.find("Volkswagen", "Jetta", 2019))
    }

    @Test
    fun everyShippedEntryNamesWhereItWasChecked() {
        assertTrue(checkedPorts.entries.all { it.source.isNotBlank() && it.where.isNotBlank() })
    }

    @Test
    fun theShippedTableHoldsNoEntryUntilATestCarIsChecked() {
        assertEquals(emptyList(), checkedPorts.entries)
    }
}
