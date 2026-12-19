package app.otto.bedrock

import app.otto.model.UserName
import app.otto.voice.Distilled
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryId
import app.otto.voice.MemoryKind
import app.otto.voice.PreferredShop
import app.otto.voice.ProfileChoice
import app.otto.voice.RepairBudget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class DistilAnswerTest {
    private fun of(answer: String) = DistilAnswer.of(Json.parseToJsonElement(answer).jsonObject)

    @Test
    fun everyActionInTheAnswerBecomesItsChange() {
        val answer = of(
            """{"note": "Talked about the shake", "changes": [
                {"action": "learn", "kind": "car", "text": "Parks outside"},
                {"action": "replace", "id": "1-0", "text": "Shakes above 65 mph"},
                {"action": "mentioned", "id": "1-2"},
                {"action": "resolve", "id": "1-1"}
            ]}""",
        )
        val changes = listOf(
            MemoryChange.Learn(MemoryKind.AboutCar, "Parks outside"),
            MemoryChange.Replace(MemoryId("1-0"), "Shakes above 65 mph"),
            MemoryChange.Mentioned(MemoryId("1-2")),
            MemoryChange.Resolve(MemoryId("1-1")),
        )
        assertEquals(Distilled.Changes("Talked about the shake", changes), answer)
    }

    @Test
    fun anAnswerWithNoChangesListIsUnreadable() {
        assertNull(of("""{"note": "n"}"""))
        assertNull(of("""{"note": "n", "changes": "none"}"""))
    }

    @Test
    fun aChangeWithNoIdOrAnUnknownActionMakesTheWholeAnswerUnreadable() {
        assertNull(of("""{"note": "n", "changes": [{"action": "resolve"}]}"""))
        assertNull(of("""{"note": "n", "changes": [{"action": "forget", "id": "1-0"}]}"""))
    }

    @Test
    fun aNameOrADeclineInTheAnswerBecomesTheUsersName() {
        assertEquals(UserName.Known("Sam"), of("""{"note": "n", "changes": [], "user_name": " Sam "}""")?.name)
        assertEquals(UserName.Declined, of("""{"note": "n", "changes": [], "name_declined": true}""")?.name)
        assertNull(of("""{"note": "n", "changes": []}""")?.name)
        assertNull(of("""{"note": "n", "changes": [], "user_name": null}""")?.name)
        assertNull(of("""{"note": "n", "changes": [], "user_name": "${"x".repeat(UserName.MOST_CHARS + 1)}"}""")?.name)
    }

    @Test
    fun eachProfileFieldInTheAnswerBecomesItsChoice() {
        val answer = of("""{"note": "n", "changes": [], "profile": {"hands_on": "does_repairs", "answer_style": "short", "tools": null}}""")
        assertEquals(listOf(ProfileChoice.DoesRepairs, ProfileChoice.Short), answer?.profile)
    }

    @Test
    fun anAnswerWithNoProfileSetsNoField() {
        assertEquals(emptyList(), of("""{"note": "n", "changes": []}""")?.profile)
    }

    @Test
    fun anUnknownFieldOrValueMakesTheAnswerUnreadable() {
        assertNull(of("""{"note": "n", "changes": [], "profile": {"hands_on": "astronaut"}}"""))
        assertNull(of("""{"note": "n", "changes": [], "profile": {"hands_on": "shop"}}"""))
        assertNull(of("""{"note": "n", "changes": [], "profile": {"health": "fine"}}"""))
        assertNull(of("""{"note": "n", "changes": [], "profile": "does_repairs"}"""))
    }

    @Test
    fun aBudgetAndAShopInTheAnswerBecomeProfileFields() {
        val answer = of("""{"note": "n", "changes": [], "profile": {"repair_budget": 500, "preferred_shop": {"name": " Joe's Garage ", "place": "Springfield"}}}""")
        assertEquals(listOf(RepairBudget(500), PreferredShop("Joe's Garage", "Springfield")), answer?.profile)
        val noPlace = of("""{"note": "n", "changes": [], "profile": {"preferred_shop": {"name": "Joe's Garage", "place": " "}}}""")
        assertEquals(listOf(PreferredShop("Joe's Garage", null)), noPlace?.profile)
    }

    @Test
    fun aBudgetThatIsNotAWholeNumberAboveZeroOrAShopWithNoNameMakesTheAnswerUnreadable() {
        val broken = listOf(
            """{"repair_budget": 0}""",
            """{"repair_budget": -200}""",
            """{"repair_budget": 499.5}""",
            """{"repair_budget": "500"}""",
            """{"preferred_shop": {"place": "Springfield"}}""",
            """{"preferred_shop": {"name": "  "}}""",
            """{"preferred_shop": "Joe's Garage"}""",
        )
        broken.forEach { assertNull(of("""{"note": "n", "changes": [], "profile": $it}"""), it) }
    }
}
