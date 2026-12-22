package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class SameFactTwiceTest {
    private fun wording(at: Instant, text: String, resolved: Instant? = null, words: Boolean = true, state: Boolean = true) = CallWording(at, text, resolved, words, state)

    private fun fact(id: String, vararg wordings: CallWording) = Remembered.AboutUser(MemoryId(id), wordings.last().text, wordings.first().call, wordings.map { it.call }.toSet(), wordings.asList())

    private fun issue(id: String, vararg wordings: CallWording, ask: NextCallAsk? = null) = Remembered.OpenIssue(
        MemoryId(id), wordings.last { it.wordsChanged }.text, wordings.first().call, wordings.map { it.call }.toSet(), gtiId,
        wordings.last { it.stateChanged }.resolved?.let(IssueState::Resolved) ?: IssueState.Open, wordings.asList(), ask,
    )

    private suspend fun joined(vararg facts: Remembered): List<Remembered> {
        val results = listOf(facts.asList(), facts.reversed()).map { order ->
            val phone = phoneHolding(memoryOf(order.first()), someMarks)
            assertTrue(phone.take(phoneHolding(memoryOf(*order.drop(1).toTypedArray())).parts()))
            val once = phone.parts()
            assertTrue(phone.take())
            assertEquals(once, phone.parts(), "the rules ran twice")
            once to phone.store().memories
        }
        assertEquals(results[0].first, results[1].first, "in either order")
        return results[0].second
    }

    @Test
    fun theOneWithTheSmallestIdStaysWithTheCallsOfAll() = runTest {
        val kept = joined(
            fact("b", wording(lastWeek + 1.hours, "Lives in Denver")),
            fact("a", wording(lastWeek + 2.hours, "Has a dog"), wording(lastWeek + 3.hours, "lives in denver ")),
            fact("c", wording(lastWeek, "Lives in Denver")),
        ).single()
        assertEquals(MemoryId("a") to "lives in denver ", kept.id to kept.text)
        assertEquals((0..3).map { lastWeek + it.hours }.toSet(), kept.sources)
        assertEquals(listOf("Lives in Denver", "Lives in Denver", "Has a dog", "lives in denver "), kept.wordings.sortedBy { it.call }.map { it.text })
    }

    @Test
    fun factsOfAnotherKindOrAnotherCarStayApart() = runTest {
        val apart = listOf(userFact("Shakes", id = "a"), carFact("Shakes", id = "b"), carFact("Shakes", civicId, id = "c"), openIssue("Shakes", id = "d"), openIssue("Shakes", civicId, id = "e"))
        assertEquals(apart.map { it.id }.toSet(), joined(*apart.toTypedArray()).map { it.id }.toSet())
    }

    @Test
    fun anIssueResolvedAfterTheOtherPhoneToldOfItIsResolved() = runTest {
        val resolved = issue("a", wording(lastWeek, "Shakes"), wording(lastWeek + 2.days, "Shakes", resolved = lastWeek + 2.days, words = false))
        val open = issue("b", wording(lastWeek + 1.days, "Shakes"))
        assertEquals(listOf<IssueState>(IssueState.Resolved(lastWeek + 2.days)), joined(resolved, open).map { (it as Remembered.OpenIssue).state })
    }

    @Test
    fun anIssueToldAgainAfterItWasResolvedIsOpenAndAsksWhatTheLastCallLeft() = runTest {
        val resolved = issue("a", wording(lastWeek, "Shakes"), wording(lastWeek + 1.days, "Shakes", resolved = lastWeek + 1.days, words = false), ask = NextCallAsk("Early?", lastWeek))
        val again = issue("b", wording(lastWeek + 2.days, "Shakes"), ask = NextCallAsk("Late?", lastWeek + 2.days))
        val kept = joined(resolved, again).single() as Remembered.OpenIssue
        assertEquals(IssueState.Open to "Late?", kept.state to kept.nextCallAsk?.question)
    }

    @Test
    fun twoIssuesThatBothClosedByAgeStayClosedAsOne() = runTest {
        val kept = joined(issue("a", wording(today - 100.days, "Shakes")), issue("b", wording(today - 95.days, "Shakes"))).single() as Remembered.OpenIssue
        assertEquals(IssueState.Resolved(today - 5.days), kept.state)
    }

    @Test
    fun oneCallThatChangedOneOfTheTwoCountsAsTheChange() = runTest {
        val call = lastWeek + 1.days
        val kept = joined(
            fact("a", wording(lastWeek, "Lives in Denver"), wording(call, "Lives in Denver", words = false, state = false)),
            fact("b", wording(lastWeek + 2.hours, "Works nights"), wording(call, "Lives in Denver", state = false)),
        ).single()
        assertEquals(wording(call, "Lives in Denver", state = false), kept.wordings.single { it.call == call })
    }

    @Test
    fun aFactThatTheFullMemoryHidesAndThatIsToldAgainIsOneFactThatALaterCallCanReword() = runTest {
        val facts = (0..MemoryCaps.USER_FACTS).map { number -> (lastWeek + number.hours).let { userFact("Fact $number", it, id = "${it.toEpochMilliseconds()}-0") } }
        val phone = phoneHolding(memoryOf(*facts.toTypedArray()), someMarks)
        suspend fun told() = phone.store().memories.map { it.text }.filter { it.startsWith("Fact 0") }
        assertEquals(emptyList(), told())
        phone.hears(today, MemoryChange.Learn(MemoryKind.AboutUser, "Fact 0"))
        phone.now = today + 1.hours
        phone.hears(phone.now, MemoryChange.Replace(phone.store().memories.single { it.text == "Fact 0" }.id, "Fact 0 no more"))
        assertEquals(listOf("Fact 0 no more"), told())
        phone.take()
        assertEquals(listOf("Fact 0 no more"), told())
    }
}
