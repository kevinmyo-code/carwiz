package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryStepOneFileTest {
    private val monday = Instant.fromEpochMilliseconds(MONDAY_MS)
    private val tuesday = Instant.fromEpochMilliseconds(TUESDAY_MS)
    private val file = FakeMemoryFile(text = STEP_ONE_FILE)
    private val copy = FakeUnreadableCopy()
    private val book = MemoryBook(file, copy, { tuesday + 1.days }, VoiceLog {})

    @Test
    fun aFileWrittenByStepOneIsReadWithTheCallsEachMemoryCameFrom() = runTest {
        book.load()
        val kept = book.kept()!!
        assertEquals(setOf(monday, tuesday), kept.memories.single { it.text == "Shakes above 60 mph" }.sources)
        assertEquals(setOf(monday), kept.memories.single { it.text == "Drives the highway to work" }.sources)
        assertEquals(null, copy.text)
    }

    @Test
    fun deletingACallFromAStepOneFileForgetsWhatWasLearnedOnlyFromIt() = runTest {
        book.load()
        assertTrue(book.forgetCall(monday))
        val reread = MemoryBook(file, copy, { tuesday + 1.days }, VoiceLog {}).apply { load() }.kept()!!
        assertEquals(listOf("Shakes above 60 mph"), reread.memories.map { it.text })
        assertEquals(setOf(tuesday), reread.memories.single().sources)
        assertEquals(listOf(tuesday), reread.notes.map { it.call })
    }

    private companion object {
        const val MONDAY_MS = 1_796_893_200_000L
        const val TUESDAY_MS = 1_796_979_600_000L

        val STEP_ONE_FILE = """
            {"memories":[
              {"id":"$MONDAY_MS-0","kind":"issue","text":"Shakes above 60 mph","learnedMs":$MONDAY_MS,"sourcesMs":[$MONDAY_MS,$TUESDAY_MS],"car":"GTI"},
              {"id":"$MONDAY_MS-1","kind":"user","text":"Drives the highway to work","learnedMs":$MONDAY_MS,"sourcesMs":[$MONDAY_MS]}
            ],
            "notes":[{"callMs":$MONDAY_MS,"car":"GTI","text":"Asked about a shake"},{"callMs":$TUESDAY_MS,"car":"GTI","text":"Shake again"}],
            "ledger":[{"callMs":$MONDAY_MS,"state":"done"},{"callMs":$TUESDAY_MS,"state":"done"}]}
        """.trimIndent()
    }
}
