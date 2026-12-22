package app.otto.voice

import app.otto.sync.PartKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonElement

private const val LEARNED = """{"callMs":1,"text":"Shakes at 60"}"""
private const val REWORDED = """{"callMs":2,"text":"Shakes at 70","stateChanged":false}"""
private const val MENTIONED = """{"callMs":3,"text":"Shakes at 60","wordsChanged":false,"stateChanged":false}"""
private const val RESOLVED = """{"callMs":4,"text":"Shakes at 60","resolvedMs":4,"wordsChanged":false}"""

private fun issue(text: String, vararg wordings: String, resolvedMs: Long? = null, askFrom: Long? = null): String {
    val calls = wordings.map { it.substringAfter("\"callMs\":").substringBefore(",") }
    val resolved = resolvedMs?.let { ""","resolvedMs":$it""" }.orEmpty()
    val ask = askFrom?.let { ""","nextCallAsk":{"question":"Still shaking after call $it?","callMs":$it}""" }.orEmpty()
    return """{"id":"shake","kind":"issue","text":"$text","learnedMs":1,"sourcesMs":[${calls.joinToString(",")}],"car":"GTI"$resolved,"wordings":[${wordings.joinToString(",")}]$ask}"""
}

private fun fact(kind: String, text: String, vararg sources: Long, rest: String = "") =
    """{"id":"shake","kind":"$kind","text":"$text","learnedMs":1,"sourcesMs":[${sources.joinToString(",")}]$rest}"""

class MemoryPartMergingTest {
    private val synced = MemoryPhone().synced

    private fun json(key: PartKey, text: String): JsonElement = jsonParts(key to text).getValue(key)

    private fun assertMerged(expected: String, older: String, newer: String, key: PartKey = factKey("shake")) {
        val merged = synced.merge(key, json(key, older), json(key, newer))
        assertEquals(expected, merged.toString())
        assertEquals(expected, synced.merge(key, json(key, older), merged!!).toString(), "merged again with the older side")
        assertEquals(expected, synced.merge(key, merged, json(key, newer)).toString(), "merged again with the newer side")
    }

    private fun assertMergedInEitherOrder(expected: String, one: String, two: String, key: PartKey = factKey("shake")) {
        assertMerged(expected, older = one, newer = two, key)
        assertMerged(expected, older = two, newer = one, key)
    }

    @Test
    fun theWordingsOfBothSidesJoinInTheOrderOfTheirCalls() {
        assertMergedInEitherOrder(
            issue("Shakes at 70", LEARNED, REWORDED, MENTIONED),
            issue("Shakes at 70", LEARNED, REWORDED),
            issue("Shakes at 60", LEARNED, MENTIONED),
        )
    }

    @Test
    fun aRewordOnOnePhoneAndAResolveOnTheOtherBothCount() {
        assertMergedInEitherOrder(
            issue("Shakes at 70", LEARNED, REWORDED, RESOLVED, resolvedMs = 4),
            issue("Shakes at 70", LEARNED, REWORDED),
            issue("Shakes at 60", LEARNED, RESOLVED, resolvedMs = 4),
        )
    }

    @Test
    fun theNextCallAsksWhatTheLastCallToRewordTheIssueLeft() {
        assertMergedInEitherOrder(
            issue("Shakes at 70", LEARNED, REWORDED, MENTIONED, askFrom = 2),
            issue("Shakes at 70", LEARNED, REWORDED, askFrom = 2),
            issue("Shakes at 60", LEARNED, MENTIONED, askFrom = 1),
        )
    }

    @Test
    fun aRewordThatLeftNoQuestionTakesTheOlderOneAway() {
        assertMergedInEitherOrder(
            issue("Shakes at 70", LEARNED, REWORDED, MENTIONED),
            issue("Shakes at 70", LEARNED, REWORDED),
            issue("Shakes at 60", LEARNED, MENTIONED, askFrom = 1),
        )
    }

    @Test
    fun aCallThatOnlyMentionedTheIssueKeepsTheQuestion() {
        assertMergedInEitherOrder(
            issue("Shakes at 60", LEARNED, MENTIONED, askFrom = 1),
            issue("Shakes at 60", LEARNED, askFrom = 1),
            issue("Shakes at 60", LEARNED, MENTIONED),
        )
    }

    @Test
    fun twoWordingsOfOneCallAreTheNewerSides() {
        val other = """{"callMs":2,"text":"Shakes at 80","stateChanged":false}"""
        val one = issue("Shakes at 70", LEARNED, REWORDED)
        val two = issue("Shakes at 80", LEARNED, other)
        assertMerged(two, older = one, newer = two)
        assertMerged(one, older = two, newer = one)
    }

    @Test
    fun anIssueThatClosedByAgeIsOpenAgainWhenTheOtherPhoneHeardOfItLater() {
        assertMergedInEitherOrder(
            issue("Shakes at 60", LEARNED, MENTIONED),
            issue("Shakes at 60", LEARNED, resolvedMs = 7_776_000_001),
            issue("Shakes at 60", LEARNED, MENTIONED),
        )
    }

    @Test
    fun aFactFromBeforeWordingsGivesItsTextToEachOfItsCalls() {
        val old = fact("user", "Night driver", 1, 3)
        val reworded = """{"callMs":4,"text":"Day driver","stateChanged":false}"""
        val new = fact("user", "Day driver", 1, 4, rest = ""","wordings":[{"callMs":1,"text":"Night driver"},$reworded]""")
        val joined = fact("user", "Day driver", 1, 3, 4, rest = ""","wordings":[{"callMs":1,"text":"Night driver"},{"callMs":3,"text":"Night driver"},$reworded]""")
        assertMergedInEitherOrder(joined, old, new)
    }

    @Test
    fun whatACallSaidWinsOverWhatAFactFromBeforeWordingsOnlyImplies() {
        val closedByAge = fact("issue", "Shakes at 60", 1, rest = ""","car":"GTI","resolvedMs":7776000001""")
        val heardLater = issue("Shakes at 60", LEARNED, MENTIONED)
        assertMergedInEitherOrder(heardLater, closedByAge, heardLater)
    }

    @Test
    fun twoFactsOfDifferentKindsAreTheNewerOne() {
        val user = fact("user", "Night driver", 1)
        val car = fact("car", "Runs winter tyres", 2, rest = ""","car":"GTI"""")
        assertMerged(car, older = user, newer = car)
        assertMerged(user, older = car, newer = user)
    }

    @Test
    fun aNoteIsTheNewerOne() {
        val one = """{"callMs":9,"car":"GTI","text":"One"}"""
        val two = """{"callMs":9,"text":"Two"}"""
        assertMerged(two, older = one, newer = two, noteKeyAt(9))
        assertMerged(one, older = two, newer = one, noteKeyAt(9))
    }

    @Test
    fun ofTwoTimesThatTheUserForgotTheSameThingTheLaterOneHolds() {
        listOf(forgottenKey(factKey("shake")), forgottenKey(noteKeyAt(9)), forgottenKey(traitKey("tools")), forgotEverythingKey).forEach { key ->
            assertMerged("""{"atMs":6}""", older = """{"atMs":5}""", newer = """{"atMs":6}""", key)
            assertMerged("""{"atMs":6}""", older = """{"atMs":6}""", newer = """{"atMs":5}""", key)
        }
        assertMerged("{}", older = "{}", newer = "{}", deletedCallKey(9))
    }

    @Test
    fun theCallsThatTwoPhonesBroughtInTheSameMomentAllCount() {
        assertMergedInEitherOrder("""{"callsMs":[1,2,3]}""", """{"callsMs":[1,3]}""", """{"callsMs":[2,3]}""", broughtKey(callAt(9)))
    }

    @Test
    fun aTraitIsTheOneLearnedLaterAndTheNewerOnATie() {
        val early = """{"slot":"tools","choice":"hand_tools","learnedMs":5}"""
        val late = """{"slot":"tools","choice":"full_garage","learnedMs":6}"""
        val tie = """{"slot":"tools","choice":"jack_and_stands","learnedMs":5}"""
        assertMerged(late, older = early, newer = late, traitKey("tools"))
        assertMerged(late, older = late, newer = early, traitKey("tools"))
        assertMerged(tie, older = early, newer = tie, traitKey("tools"))
        assertMerged(early, older = tie, newer = early, traitKey("tools"))
    }
}
