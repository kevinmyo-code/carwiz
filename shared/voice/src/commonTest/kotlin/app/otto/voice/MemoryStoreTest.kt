package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class MemoryStoreTest {
    private fun talk(started: Instant, vararg said: String = arrayOf("My car shakes above 60", "Only on the highway")) = aCall(started).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = said.mapIndexed { at, words -> PastLine.Said(Who.User, words, at.seconds) },
    )

    private fun pending(vararg calls: PastCall) = calls.fold(MemoryStore.Empty) { store, call -> store.tracked(call) }

    @Test
    fun oneLineOfThreeWordsIsSkipped() {
        val call = talk(today, "Hello, anyone there?")
        assertEquals(DistillState.Skipped(MemoryStore.NO_SENTENCE), pending(call).ledger[call.started])
    }

    @Test
    fun oneLineOfFourWordsIsDistilled() {
        val call = talk(today, "The heat doesn't work")
        assertEquals(listOf(call.started), pending(call).pending)
    }

    @Test
    fun manyShortLinesWithNoSentenceAreSkipped() {
        val call = talk(today, "Hello?", "Hello?", "Is this on?", "Okay - bye")
        assertEquals(DistillState.Skipped(MemoryStore.NO_SENTENCE), pending(call).ledger[call.started])
    }

    @Test
    fun aSentenceAmongShortLinesIsDistilled() {
        val call = talk(today, "Hi", "The passenger side heat doesn't work", "Thanks")
        assertEquals(listOf(call.started), pending(call).pending)
    }

    @Test
    fun aGuestCarCallIsNeverDistilledSoAFriendsCarNeverBecomesAUserFact() {
        val guest = talk(today).copy(garageCar = PastCallCar.Guest)
        assertEquals(DistillState.Skipped(MemoryStore.GUEST_CAR), pending(guest).ledger[guest.started])
    }

    @Test
    fun aCallWhoseGarageCarChangedIsNeverDistilled() {
        val changed = talk(today).copy(garageCar = PastCallCar.Changed)
        assertEquals(DistillState.Skipped(MemoryStore.CAR_CHANGED), pending(changed).ledger[changed.started])
    }

    @Test
    fun aDistilLearnsReplacesAndResolvesAndKeepsTheNote() {
        val first = talk(today)
        val learned = pending(first).distilled(
            first,
            listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph"), MemoryChange.Learn(MemoryKind.AboutCar, "Parks outside")),
            "Asked about a shake at speed",
        )
        val issue = learned.memories.filterIsInstance<Remembered.OpenIssue>().single()
        val fact = learned.memories.filterIsInstance<Remembered.AboutCar>().single()
        val second = talk(today + 2.days)
        val next = learned.tracked(second).distilled(second, listOf(MemoryChange.Resolve(issue.id), MemoryChange.Replace(fact.id, "Parks in a garage")), null)
        assertEquals(IssueState.Resolved(second.started), next.memories.filterIsInstance<Remembered.OpenIssue>().single().state)
        val replaced = next.memories.filterIsInstance<Remembered.AboutCar>().single()
        assertEquals("Parks in a garage", replaced.text)
        assertEquals(setOf(first.started, second.started), replaced.sources)
        assertEquals(listOf(CallNote(first.started, gtiId, "Asked about a shake at speed")), next.notes)
        assertEquals(DistillState.Done, next.ledger[second.started])
    }

    @Test
    fun aSecondDistilOfTheSameCallChangesNothing() {
        val call = talk(today)
        val once = pending(call).distilled(call, listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Drives at night")), "Note")
        assertEquals(once, once.distilled(call, listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Something else")), "Other"))
    }

    @Test
    fun threeFailuresGiveUpOnTheCall() {
        val call = talk(today)
        val once = pending(call).failed(call.started, "timeout")
        assertEquals(DistillState.Pending(1), once.ledger[call.started])
        assertEquals(DistillState.GaveUp("timeout"), once.failed(call.started, "timeout").failed(call.started, "timeout").ledger[call.started])
    }

    @Test
    fun atTheCapTheOldestMemoryOfThatKindGoes() {
        val facts = (1..MemoryCaps.CAR_FACTS + 1).map { carFact("Fact $it", at = today + it.days) }
        val issues = (1..MemoryCaps.OPEN_ISSUES + 1).map { openIssue("Issue $it", at = today + it.days) }
        val users = (1..MemoryCaps.USER_FACTS + 1).map { userFact("User $it", at = today + it.days) }
        val other = carFact("Other car", car = civicId)
        val kept = MemoryCaps.within(facts + issues + users + other)
        assertEquals((facts.drop(1) + issues.drop(1) + users.drop(1) + other).toSet(), kept.toSet())
    }

    @Test
    fun anOpenIssueClosesAfterNinetyQuietDaysShowsClosedForThirtyThenGoes() {
        val store = MemoryStore(listOf(openIssue("Shakes")), emptyList(), emptyMap())
        val closed = MemoryAge.aged(store, lastWeek + 91.days).memories.single() as Remembered.OpenIssue
        assertEquals(IssueState.Resolved(lastWeek + 90.days), closed.state)
        assertEquals(emptyList(), MemoryAge.aged(store, lastWeek + 121.days).memories)
    }

    @Test
    fun aMemoryExpiresAYearAfterItsNewestSource() {
        val replaced = userFact("Night driver").copy(sources = setOf(lastWeek, lastWeek + 100.days))
        val store = MemoryStore(listOf(replaced, userFact("Old")), listOf(CallNote(lastWeek, gtiId, "Old note")), mapOf(lastWeek to DistillState.Done))
        val aged = MemoryAge.aged(store, lastWeek + 366.days)
        assertEquals(listOf<Remembered>(replaced), aged.memories)
        assertEquals(emptyList(), aged.notes)
        assertEquals(emptyMap(), aged.ledger)
    }

    @Test
    fun aCallSeesTheNewestSliceOfEachCarAndOnlyOpenIssuesAndRecentNotes() {
        val now = lastWeek + 10.days
        val store = MemoryStore(
            (1..10).map { userFact("User $it", at = lastWeek + it.hours()) } +
                (1..7).map { carFact("Fact $it", at = lastWeek + it.hours()) } +
                (1..4).map { openIssue("Issue $it", at = lastWeek + it.hours()) } +
                openIssue("Fixed", state = IssueState.Resolved(now)),
            listOf(CallNote(lastWeek - 10.days, gtiId, "Too old"), CallNote(lastWeek, gtiId, "A"), CallNote(lastWeek + 1.days, gtiId, "B"), CallNote(lastWeek + 2.days, gtiId, "C")),
            mapOf(lastWeek to DistillState.Done, now to DistillState.Pending(0), lastWeek + 1.days to DistillState.GaveUp("timeout")),
        )
        val recall = RecallSlice.of(store, now)
        assertEquals((10 downTo 3).map { "User $it" }, recall.user.map { it.text })
        val gti = recall.cars.getValue(gtiId)
        assertEquals((7 downTo 3).map { "Fact $it" }, gti.facts.map { it.text })
        assertEquals((4 downTo 2).map { "Issue $it" }, gti.issues.map { it.text })
        assertEquals(listOf("C", "B"), gti.lastCalls.map { it.text })
        assertEquals(listOf(now, lastWeek + 1.days), recall.unread)
    }

    @Test
    fun aStoreSurvivesTheFileRoundTrip() {
        val store = MemoryStore(
            listOf(userFact("Night driver"), carFact("Parks outside"), openIssue("Shakes", state = IssueState.Resolved(today))),
            listOf(CallNote(lastWeek, gtiId, "Note"), CallNote(today, null, "No car")),
            mapOf(lastWeek to DistillState.Done, today to DistillState.Pending(2), today + 1.days to DistillState.Skipped("short"), today + 2.days to DistillState.GaveUp("timeout")),
        )
        assertEquals(store, MemoryRecord.of(store).store())
    }

    private fun Int.hours() = (this * 3_600).seconds
}
