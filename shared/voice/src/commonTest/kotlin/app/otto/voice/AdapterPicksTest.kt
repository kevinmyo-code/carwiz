package app.otto.voice

import kotlin.test.Test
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
    fun theCloneNoteSaysWhatTheListingMustSayAndThatPinPairedOnesWontConnect() {
        val note = AdapterPicks.CLONES
        listOf("\"Bluetooth 4.0\"", "\"BLE\"", "\"works with iPhone\"", "listing", "PIN like 1234", "won't connect").forEach {
            assertTrue(it in note, "\"$it\" missing from: $note")
        }
    }

    @Test
    fun theCloneNoteNamesNoProposedPick() {
        assertTrue(AdapterPicks.proposed.none { it.name in AdapterPicks.CLONES })
    }
}
