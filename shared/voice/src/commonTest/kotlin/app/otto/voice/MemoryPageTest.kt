package app.otto.voice

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class MemoryPageTest {
    private val monday = Instant.parse("2026-12-12T09:00:00Z")
    private val tuesday = monday + 1.days
    private val gti = CarId("gti")

    @Test
    fun anEmptyStoreMakesAnEmptyPage() {
        assertTrue(MemoryPage.of(MemoryStore.Empty).empty)
    }

    @Test
    fun itGroupsByYouAndEachCarNewestFirst() {
        val older = Remembered.AboutUser(MemoryId("u1"), "Drives to work", monday, setOf(monday))
        val newer = Remembered.AboutUser(MemoryId("u2"), "Tows a trailer", tuesday, setOf(tuesday))
        val issue = Remembered.OpenIssue(MemoryId("i1"), "Shakes above 60 mph", monday, setOf(monday), gti, IssueState.Open)
        val page = MemoryPage.of(MemoryStore(listOf(older, issue, newer), emptyList(), emptyMap()))
        assertEquals(listOf<Remembered>(newer, older), page.aboutYou)
        assertEquals(listOf(CarMemories(gti, listOf(issue))), page.cars)
    }

    @Test
    fun theProfileComesInFieldOrderAndAloneMakesThePageNotEmpty() {
        val shop = ProfileTrait(ProfileChoice.Shop, monday)
        val tools = ProfileTrait(ProfileChoice.HandTools, tuesday)
        val page = MemoryPage.of(MemoryStore(emptyList(), emptyList(), emptyMap(), mapOf(ProfileSlot.FixPreference to shop, ProfileSlot.Tools to tools)))
        assertEquals(listOf(tools, shop), page.profile)
        assertFalse(page.empty)
    }

    @Test
    fun notesAndUnreadCallsComeNewestFirstAndOnlyUnreadCallsAreListed() {
        val notes = listOf(CallNote(monday, null, "Asked about tyres"), CallNote(tuesday, null, "Asked about oil"))
        val ledger = mapOf(
            monday to DistillState.GaveUp("timeout"),
            tuesday to DistillState.Pending(0),
            tuesday + 1.days to DistillState.Done,
            tuesday + 2.days to DistillState.Skipped(MemoryStore.SWITCHED_OFF),
        )
        val page = MemoryPage.of(MemoryStore(emptyList(), notes, ledger))
        assertEquals(notes.reversed(), page.notes)
        assertEquals(listOf(UnreadCall(tuesday, waiting = true), UnreadCall(monday, waiting = false)), page.unread)
    }
}
