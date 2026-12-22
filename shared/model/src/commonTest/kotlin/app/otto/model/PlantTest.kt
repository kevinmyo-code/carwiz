package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class PlantTest {
    @Test
    fun anAmericanOrCanadianPlantIsNamedByItsStateAndAnyOtherByItsCountry() {
        assertEquals("Dearborn, Michigan", Plant("Dearborn", "Michigan", "United States").place)
        assertEquals("Oakville, Ontario", Plant("Oakville", "Ontario", "Canada").place)
        assertEquals("Suzuka, Japan", Plant("Suzuka", "Mie", "Japan").place)
        assertEquals("Born, Netherlands", Plant("Born", country = "Netherlands").place)
    }

    @Test
    fun aPlantWithPartsMissingIsNamedByWhatIsKnown() {
        assertEquals("Vance, United States", Plant("Vance", country = "United States").place)
        assertEquals("Georgia, United States", Plant(state = "Georgia", country = "United States").place)
        assertEquals("Dearborn, Michigan", Plant("Dearborn", "Michigan").place)
        assertEquals("Germany", Plant(country = "Germany").place)
        assertEquals("the Netherlands", Plant(country = "Netherlands").place)
    }
}
