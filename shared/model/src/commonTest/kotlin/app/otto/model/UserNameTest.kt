package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UserNameTest {
    @Test
    fun anEmptiedNameIsDeclinedSoOttoStopsAsking() {
        assertEquals(UserName.Declined, UserName.typed("  "))
    }

    @Test
    fun aTypedNameIsTrimmedAndATooLongOneIsRefused() {
        assertEquals(UserName.Known("Sam"), UserName.typed(" Sam "))
        assertNull(UserName.typed("a".repeat(UserName.MOST_CHARS + 1)))
    }
}
