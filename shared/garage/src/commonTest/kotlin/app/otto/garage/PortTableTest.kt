package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PortTableTest {
    private val golf = CheckedPort(
        "Volkswagen",
        setOf("Golf GTI", "GTI"),
        2015..2021,
        PortSpot.At("left of the steering column, above the hood release"),
        "checked in the car",
    )
    private val table = PortTable(listOf(golf))

    @Test
    fun aCarMatchesOnMakeAndAnyModelNameIgnoringCaseAndSpacesWithinTheYears() {
        assertEquals(golf, table.find("VOLKSWAGEN", " golf gti ", 2015))
        assertEquals(golf, table.find("volkswagen", "GTI", 2021))
    }

    @Test
    fun anotherYearOrModelIsNotInTheTable() {
        assertNull(table.find("Volkswagen", "Golf GTI", 2014))
        assertNull(table.find("Volkswagen", "Golf GTI", 2022))
        assertNull(table.find("Volkswagen", "Jetta", 2019))
    }

    @Test
    fun everyShippedEntryNamesItsModelsItsSpotAndTheWebPageItWasCheckedOn() {
        checkedPorts.entries.forEach { entry ->
            assertTrue(entry.source.startsWith("https://"), entry.source)
            assertTrue(entry.models.isNotEmpty() && entry.models.none { it.isBlank() }, entry.toString())
            assertTrue(spokenText(entry.spot).isNotBlank(), entry.toString())
        }
    }

    @Test
    fun noTwoShippedEntriesClaimTheSameModelInTheSameYear() {
        val claims = checkedPorts.entries.flatMap { entry ->
            entry.models.flatMap { model -> entry.years.map { year -> Triple(entry.make.lowercase(), model.lowercase(), year) } }
        }
        assertEquals(emptyList(), claims.groupBy { it }.filterValues { it.size > 1 }.keys.toList())
    }

    @Test
    fun theShippedTableFindsEachGenerationByAnyOfItsNames() {
        assertEquals(PortSpot.At(e36WithObd2), checkedPorts.find("BMW", "328i", 1997)?.spot)
        assertEquals(PortSpot.At(e46), checkedPorts.find("BMW", "E46", 2003)?.spot)
        assertEquals(PortSpot.At(civicFd), checkedPorts.find("Honda", "Civic", 2008)?.spot)
        assertTrue(checkedPorts.find("Mazda", "Miata", 1994)?.spot is PortSpot.NoObd2Port)
        assertTrue(checkedPorts.find("BMW", "325i", 1994)?.spot is PortSpot.NoObd2Port)
    }

    private val e36WithObd2 =
        "under the dashboard on the driver's side, left of the steering column near the clutch, behind a panel marked OBD " +
            "with a coin screw, with a cap on the plug"
    private val e46 = "under the dashboard on the driver's side, left of the steering column, behind a cover marked OBD"
    private val civicFd = "under the dashboard, just right of the steering column"

    private fun spokenText(spot: PortSpot): String = when (spot) {
        is PortSpot.At -> spot.where
        is PortSpot.NoObd2Port -> spot.instead
    }
}
