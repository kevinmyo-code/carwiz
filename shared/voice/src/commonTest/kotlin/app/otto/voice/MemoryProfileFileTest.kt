package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class MemoryProfileFileTest {
    private val monday = Instant.fromEpochMilliseconds(MONDAY_MS)

    private suspend fun read(text: String) = MemoryBook(FakeMemoryFile(text = text), FakeUnreadableCopy(), { monday + 1.days }, VoiceLog {}).apply { load() }

    private fun file(profile: String?) = """
        {"memories":[],"notes":[],"ledger":[{"callMs":$MONDAY_MS,"state":"done"}]${profile?.let { ""","profile":$it""" }.orEmpty()}}
    """.trimIndent()

    @Test
    fun aFileFromBeforeTheProfileLoadsWithAnEmptyProfile() = runTest {
        assertEquals(emptyMap(), read(file(profile = null)).kept()!!.profile)
    }

    @Test
    fun eachSavedFieldIsReadWithTheCallThatSetIt() = runTest {
        val kept = read(file("""[{"slot":"tools","choice":"hand_tools","learnedMs":$MONDAY_MS}]""")).kept()!!
        assertEquals(mapOf(ProfileSlot.Tools to ProfileTrait(ProfileChoice.HandTools, monday)), kept.profile)
    }

    @Test
    fun anUnknownValueOrAValueFromAnotherFieldOrTwoValuesForOneFieldMakeTheFileUnreadable() = runTest {
        val broken = listOf(
            """[{"slot":"tools","choice":"a_robot","learnedMs":$MONDAY_MS}]""",
            """[{"slot":"tools","choice":"shop","learnedMs":$MONDAY_MS}]""",
            """[{"slot":"pets","choice":"hand_tools","learnedMs":$MONDAY_MS}]""",
            """[{"slot":"tools","choice":"hand_tools","learnedMs":$MONDAY_MS},{"slot":"tools","choice":"full_garage","learnedMs":$MONDAY_MS}]""",
        )
        broken.forEach { assertEquals(Recall.Unreadable, read(file(it)).recall(), it) }
    }

    private companion object {
        const val MONDAY_MS = 1_796_893_200_000L
    }
}
