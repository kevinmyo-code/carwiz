package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class RoundingTest {
    @Test
    fun roundingKeepsTheUnitsPrecision() {
        assertEquals(listOf("14.40", "-12.5", "0.45", "1726", "0.0"), listOf(14.4.rounded(2), (-12.5).rounded(1), 0.45.rounded(2), 1726.4.rounded(0), (-0.04).rounded(1)))
    }

    @Test
    fun aSignedValueShowsItsPlusAndZeroShowsNone() {
        assertEquals(listOf("+9.0", "-2.5", "0.0"), listOf(9.0.rounded(1, signed = true), (-2.5).rounded(1, signed = true), 0.0.rounded(1, signed = true)))
    }

    @Test
    fun groupingPutsACommaBetweenThousands() {
        assertEquals(listOf("2,410", "820", "-12,345.6", "1,000,000"), listOf(2410.0.rounded(0, grouped = true), 820.0.rounded(0, grouped = true), (-12345.6).rounded(1, grouped = true), 1e6.rounded(0, grouped = true)))
    }
}
