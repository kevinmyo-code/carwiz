package app.otto.garage.walk

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals

class LookDirectionTest {
    @Test
    fun theHeadingTurnsClockwiseFromNorth() {
        val headings = listOf(0.0 to 1.0, 1.0 to 0.0, 0.0 to -1.0, -1.0 to 0.0).map { (east, north) -> lookAlong(east, north, up = 0.0).heading }

        headings.zip(listOf(0.0, 90.0, 180.0, 270.0)).forEach { (heading, expected) -> assertEquals(expected, heading, absoluteTolerance = 1e-9) }
    }

    @Test
    fun lookingDownGivesANegativePitch() {
        val half = sqrt(0.5)

        assertEquals(-45.0, lookAlong(east = 0.0, north = half, up = -half).pitch, absoluteTolerance = 1e-9)
    }

    @Test
    fun aValueJustPastStraightDownStillCounts() {
        assertEquals(-90.0, lookAlong(east = 0.0, north = 0.0, up = -1.0000001).pitch, absoluteTolerance = 1e-9)
    }
}
