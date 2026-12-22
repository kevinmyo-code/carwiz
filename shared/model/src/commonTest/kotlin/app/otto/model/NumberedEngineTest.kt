package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberedEngineTest {
    private fun engine(layout: EngineLayout, order: CylinderOrder) = NumberedEngine(EnginePlan(layout, EngineMount.Lengthwise), order)

    @Test
    fun aFordV8NumbersOneBankAfterTheOther() {
        assertEquals(listOf(listOf(1, 2, 3, 4), listOf(5, 6, 7, 8)), engine(EngineLayout.V8, CylinderOrder.BankByBank).banks)
    }

    @Test
    fun aPentastarPutsTheOddCylindersInOneBankAndTheEvenOnesInTheOther() {
        assertEquals(listOf(listOf(1, 3, 5), listOf(2, 4, 6)), engine(EngineLayout.V6, CylinderOrder.Alternating).banks)
    }

    @Test
    fun aCoilSwapsWithTheNextCylinderBackInItsOwnBank() {
        val v8 = engine(EngineLayout.V8, CylinderOrder.BankByBank)
        assertEquals(listOf(2, 3, 4, 3, 6, 7, 8, 7), (1..8).map { v8.swapPartnerOf(it) })
        assertEquals(listOf(3, 4, 5, 6, 3, 4), (1..6).map { engine(EngineLayout.V6, CylinderOrder.Alternating).swapPartnerOf(it) })
    }

    @Test
    fun aCylinderTheEngineDoesNotHaveHasNoSeat() {
        assertNull(engine(EngineLayout.Inline4, CylinderOrder.BankByBank).seatOf(5))
        assertNull(engine(EngineLayout.Inline4, CylinderOrder.BankByBank).swapPartnerOf(5))
    }
}
