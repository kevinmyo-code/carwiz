package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlinx.datetime.TimeZone

class MemoryFactsTest {
    private fun lines(recall: Recall) = MemoryFacts.lines(recall, gtiId, TimeZone.UTC)

    @Test
    fun memoryOffOrEmptySendsNoLines() {
        assertEquals(emptyList(), lines(Recall.Off))
        assertEquals(emptyList(), lines(Recall.Known.Nothing))
    }

    @Test
    fun anUnreadableFileTellsOttoHeCannotSeeHisNotes() {
        assertEquals(listOf(MemoryFacts.UNREADABLE), lines(Recall.Unreadable))
    }

    @Test
    fun theGuideComesFirstAndOtherCarsAreNeverSent() {
        val recall = Recall.Known(
            listOf(userFact("Does their own oil changes")),
            mapOf(
                gtiId to CarRecall(listOf(carFact("Parks outside")), listOf(openIssue("Shakes above 60 mph")), listOf(CallNote(lastWeek, gtiId, "Asked about a shake"))),
                civicId to CarRecall(listOf(carFact("Civic secret", car = civicId)), emptyList(), emptyList()),
            ),
            unread = emptyList(),
        )
        assertEquals(
            listOf(
                MemoryFacts.GUIDE,
                "- User: Does their own oil changes",
                "- Car: Parks outside",
                "- Open issue (2026-12-05): Shakes above 60 mph",
                "- Call 2026-12-05: Asked about a shake",
            ),
            lines(recall),
        )
    }

    @Test
    fun aProfileIsOneLineRightAfterTheGuideInFieldOrder() {
        val recall = Recall.Known(listOf(userFact("Drives at night")), emptyMap(), emptyList(), listOf(ProfileChoice.DoesRepairs, ProfileChoice.Short))
        assertEquals(
            listOf(
                MemoryFacts.GUIDE,
                "- Profile: does their own repairs; wants short, plain answers. Fit how much you explain and what you suggest to it.",
                "- User: Drives at night",
            ),
            lines(recall),
        )
    }

    @Test
    fun theBudgetAndTheShopJoinTheOneProfileLine() {
        val shop = PreferredShop("Joe's Garage", "Springfield")
        val recall = Recall.Known(emptyList(), emptyMap(), emptyList(), listOf(ProfileChoice.DoesRepairs, RepairBudget(500), shop))
        assertEquals(
            "- Profile: does their own repairs; keeps repairs under about 500; trusts the shop Joe's Garage, Springfield. " +
                "Fit how much you explain and what you suggest to it.",
            lines(recall)[1],
        )
        val noPlace = Recall.Known(emptyList(), emptyMap(), emptyList(), listOf(PreferredShop("Joe's Garage", null)))
        assertEquals("- Profile: trusts the shop Joe's Garage. Fit how much you explain and what you suggest to it.", lines(noPlace)[1])
    }

    @Test
    fun anEmptyProfileLeavesTheBlockAsItWasBeforeProfiles() {
        assertEquals(listOf(MemoryFacts.GUIDE, "- User: Drives at night"), lines(Recall.Known(listOf(userFact("Drives at night")), emptyMap(), emptyList())))
        assertEquals(emptyList(), lines(Recall.Known(emptyList(), emptyMap(), emptyList(), emptyList())))
    }

    @Test
    fun unreadNotesAreSaidSoAFailedDistilNeverReadsAsNothingToRemember() {
        val one = lines(Recall.Known(emptyList(), emptyMap(), listOf(lastWeek)))
        assertEquals("- Notes not ready: you could not take notes from your call on 2026-12-05. If the user asks about it, say so.", one.last())
        val two = lines(Recall.Known(emptyList(), emptyMap(), listOf(lastWeek + 1.days, lastWeek)))
        assertTrue("2 calls, the newest on 2026-12-06" in two.last(), two.last())
    }

    @Test
    fun aFullSliceStaysUnderTheBlockCap() {
        val long = "x".repeat(MemoryGate.MOST_CHARS)
        val recall = Recall.Known(
            List(RecallSlice.USER_FACTS) { userFact(long) },
            mapOf(
                gtiId to CarRecall(
                    List(RecallSlice.CAR_FACTS) { carFact(long) },
                    List(RecallSlice.OPEN_ISSUES) { openIssue(long) },
                    List(RecallSlice.CALL_NOTES) { CallNote(lastWeek, gtiId, long) },
                ),
            ),
            unread = List(5) { lastWeek },
        )
        val block = lines(recall).joinToString("\n")
        assertTrue(block.length <= BLOCK_CAP, "${block.length}")
    }

    private companion object {
        const val BLOCK_CAP = 3_500
    }
}
