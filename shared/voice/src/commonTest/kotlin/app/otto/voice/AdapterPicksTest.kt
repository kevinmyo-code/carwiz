package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdapterPicksTest {
    @Test
    fun theCloneNoteSaysTheyWorkWithLimitsAndAreNotRecommended() {
        val note = AdapterPicks.CLONES
        listOf("ELM327", "not recommended", "they work", "slower", "less reliable", "miss some data").forEach {
            assertTrue(it in note, "\"$it\" missing from: $note")
        }
    }

    @Test
    fun theCloneNoteNamesNoProposedPick() {
        assertTrue(AdapterPicks.proposed.none { it.name in AdapterPicks.CLONES })
    }

    @Test
    fun eachPickLinksItsPlainAmazonListing() {
        AdapterPicks.proposed.forEach { pick ->
            assertTrue(Regex("https://www\\.amazon\\.com/dp/[A-Z0-9]{10}").matches(pick.listing), pick.listing)
        }
    }

    @Test
    fun eachPickSaysItsPriceInDollarsAndWhereToBuyIt() {
        assertEquals(
            listOf("the OBDLink CX, about 80 US dollars on Amazon", "the Veepeak OBDCheck BLE Plus, about 40 US dollars on Amazon"),
            AdapterPicks.proposed.map { it.spoken },
        )
    }
}
