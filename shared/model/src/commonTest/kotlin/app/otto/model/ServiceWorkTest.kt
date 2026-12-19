package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ServiceWorkTest {
    @Test
    fun describedWorkKeepsTheWordsWithoutTheSpaceAroundThem() {
        assertEquals("Replaced the serpentine belt", ServiceWork.Described.of("  Replaced the serpentine belt \n")?.text)
    }

    @Test
    fun blankWordsAreNoWork() {
        assertNull(ServiceWork.Described.of(" \t "))
    }

    @Test
    fun wordsLongerThanTheCapAreRefusedNotCut() {
        assertEquals(ServiceWork.Described.MOST_CHARS, ServiceWork.Described.of("a".repeat(ServiceWork.Described.MOST_CHARS))?.text?.length)
        assertNull(ServiceWork.Described.of("a".repeat(ServiceWork.Described.MOST_CHARS + 1)))
    }
}
