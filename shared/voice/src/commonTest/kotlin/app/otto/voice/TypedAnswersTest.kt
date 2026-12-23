package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TypedAnswersTest {
    @Test
    fun aBudgetIsAWholeAmountAboveZero() {
        assertEquals(RepairBudget(500), RepairBudget.typed(" 500 "))
        assertEquals(RepairBudget(1500), RepairBudget.typed("$1,500"))
        listOf("", "0", "-20", "1,50", "20.5", "about 500", "99999999999").forEach { assertNull(RepairBudget.typed(it), it) }
    }

    @Test
    fun aShopNeedsANameAndMayHaveAPlace() {
        assertEquals(PreferredShop("Main Street Garage", "Leeds"), PreferredShop.typed(" Main Street Garage ", " Leeds "))
        assertEquals(PreferredShop("Main Street Garage", null), PreferredShop.typed("Main Street Garage", "  "))
        assertNull(PreferredShop.typed(" ", "Leeds"))
    }

    @Test
    fun eachSlotOffersItsOwnChoices() {
        assertEquals(listOf(ProfileChoice.DoItMyself, ProfileChoice.Shop, ProfileChoice.DependsOnCost), ProfileSlot.FixPreference.choices)
        assertEquals(emptyList(), ProfileSlot.RepairBudget.choices)
    }
}
