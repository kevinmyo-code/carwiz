package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class TypedMessageTest {
    @Test
    fun aMessageAtTheCapIsKeptWhole() {
        val message = "a".repeat(TypedMessage.MAX_CHARS)
        assertEquals(message, TypedMessage.capped(message))
    }

    @Test
    fun aLongerMessageIsCutAtTheCap() {
        assertEquals("a".repeat(TypedMessage.MAX_CHARS), TypedMessage.capped("a".repeat(TypedMessage.MAX_CHARS + 500)))
    }

    @Test
    fun theCutNeverSplitsACharacterMadeOfTwoUnits() {
        val wrench = "\uD83D\uDD27"
        val message = "a".repeat(TypedMessage.MAX_CHARS - 1) + wrench
        assertEquals("a".repeat(TypedMessage.MAX_CHARS - 1), TypedMessage.capped(message))
    }
}
