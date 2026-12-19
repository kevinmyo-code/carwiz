package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MoneyTest {
    private fun cents(text: String) = Money.typed(text)?.cents

    @Test
    fun wholeAmountsReadAsWholeUnits() {
        assertEquals(14_800L, cents("148"))
        assertEquals(14_800L, cents(" $148 "))
        assertEquals(14_800L, cents("148€"))
    }

    @Test
    fun oneOrTwoDigitsAfterTheLastPointOrCommaAreCents() {
        assertEquals(6_250L, cents("62.50"))
        assertEquals(6_250L, cents("62,5"))
        assertEquals(123_456L, cents("1.234,56"))
        assertEquals(123_456L, cents("1,234.56"))
        assertEquals(50L, cents(".5"))
    }

    @Test
    fun threeDigitsAfterAPointOrCommaGroupThousands() {
        assertEquals(123_400L, cents("1,234"))
        assertEquals(123_400L, cents("1.234"))
        assertEquals(12_345_600L, cents("123 456"))
    }

    @Test
    fun wordsSignsAndEmptyTextAreNoAmount() {
        assertNull(cents("about 60"))
        assertNull(cents("-5"))
        assertNull(cents(""))
        assertNull(cents("$"))
        assertNull(cents(","))
    }

    @Test
    fun anAmountAboveTheCapIsRefusedNotCut() {
        assertEquals(Money.MOST_CENTS, cents("999,999.99"))
        assertNull(cents("1,000,000"))
        assertNull(Money.ofCents(-1))
    }
}
