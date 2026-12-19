package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class RoundedTest {
    @Test
    fun roundingKeepsTheUnitsPrecision() {
        assertEquals(listOf("14.40", "-12.5", "0.45", "1726", "0.0"), listOf(14.4.rounded(2), (-12.5).rounded(1), 0.45.rounded(2), 1726.4.rounded(0), (-0.04).rounded(1)))
    }

    @Test
    fun aSignedFigureShowsItsPlus() {
        assertEquals(listOf("+8.7", "-3.1", "0.0"), listOf(8.7.rounded(1, signed = true), (-3.1).rounded(1, signed = true), 0.0.rounded(1, signed = true)))
    }
}
