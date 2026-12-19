package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EntryDetailsTest {
    @Test
    fun whoDidItAndTheNoteKeepTheWordsWithoutTheSpaceAroundThem() {
        assertEquals("Midas on Main St", DoneBy.of("  Midas on Main St ")?.text)
        assertEquals("5W-30, Mobil 1", EntryNote.of("\n5W-30, Mobil 1 ")?.text)
    }

    @Test
    fun blankWordsAreNoDetail() {
        assertNull(DoneBy.of("  "))
        assertNull(EntryNote.of("\t"))
    }

    @Test
    fun wordsLongerThanTheCapAreRefusedNotCut() {
        assertEquals(DoneBy.MOST_CHARS, DoneBy.of("a".repeat(DoneBy.MOST_CHARS))?.text?.length)
        assertNull(DoneBy.of("a".repeat(DoneBy.MOST_CHARS + 1)))
        assertEquals(EntryNote.MOST_CHARS, EntryNote.of("a".repeat(EntryNote.MOST_CHARS))?.text?.length)
        assertNull(EntryNote.of("a".repeat(EntryNote.MOST_CHARS + 1)))
    }
}
