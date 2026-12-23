package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class CallAskTest {
    @Test
    fun aDeeperLookIsAskedForInTheUsersOwnWords() {
        assertEquals("Take a deeper look at P0301 for me.", CallAsk.deeperLook(listOf("P0301")).words)
        assertEquals("Take a deeper look at P0171, P0174 for me.", CallAsk.deeperLook(listOf("P0171", "P0174")).words)
    }
}
