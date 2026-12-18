package app.otto.gemini

import app.otto.model.CarId
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.ProfileChoice
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiDistilProfileTest {
    private val call = PastCall(
        Instant.parse("2026-12-15T09:00:00Z"),
        "GTI",
        3.minutes,
        listOf(PastLine.Said(Who.User, "I do my own brakes", 1.seconds)),
        garageCar = PastCallCar.Own(CarId("gti")),
    )

    private fun body(profile: List<ProfileChoice>) = GeminiDistilRequest.body(call, emptyList(), profile)

    private fun asked(profile: List<ProfileChoice>): String {
        val contents = body(profile).getValue("contents").jsonArray.single().jsonObject
        return contents.getValue("parts").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content
    }

    private fun profileSchema(): JsonObject {
        val schema = body(emptyList()).getValue("generationConfig").jsonObject.getValue("responseSchema").jsonObject
        return schema.getValue("properties").jsonObject.getValue("profile").jsonObject.getValue("properties").jsonObject
    }

    @Test
    fun eachProfileFieldInTheAnswerBecomesItsChoice() {
        val answer = GeminiDistilAnswer.of("""{"note": "n", "changes": [], "profile": {"hands_on": "does_repairs", "answer_style": "short", "tools": null}}""")
        assertEquals(listOf(ProfileChoice.DoesRepairs, ProfileChoice.Short), answer?.profile)
    }

    @Test
    fun anAnswerWithNoProfileSetsNoField() {
        assertEquals(emptyList(), GeminiDistilAnswer.of("""{"note": "n", "changes": []}""")?.profile)
    }

    @Test
    fun anUnknownFieldOrValueMakesTheAnswerUnreadable() {
        assertNull(GeminiDistilAnswer.of("""{"note": "n", "changes": [], "profile": {"hands_on": "astronaut"}}"""))
        assertNull(GeminiDistilAnswer.of("""{"note": "n", "changes": [], "profile": {"hands_on": "shop"}}"""))
        assertNull(GeminiDistilAnswer.of("""{"note": "n", "changes": [], "profile": {"health": "fine"}}"""))
        assertNull(GeminiDistilAnswer.of("""{"note": "n", "changes": [], "profile": "does_repairs"}"""))
    }

    @Test
    fun theRequestShowsTheKnownProfileOrSaysThereIsNone() {
        assertTrue("Known profile:\n- tools: hand_tools\n- fix_preference: shop" in asked(listOf(ProfileChoice.HandTools, ProfileChoice.Shop)))
        assertTrue("Known profile:\nnone" in asked(emptyList()))
    }

    @Test
    fun theSchemaOffersEachFieldOnlyItsOwnValues() {
        val schema = profileSchema()
        assertEquals(setOf("hands_on", "tools", "answer_style", "fix_preference"), schema.keys)
        assertEquals(listOf("short", "step_by_step", "technical"), schema.getValue("answer_style").jsonObject.getValue("enum").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun theInstructionsSetAFieldOnlyFromWhatTheUserSaidPlainly() {
        assertTrue("Set a field only when the user said it plainly in this call" in GeminiDistilRequest.INSTRUCTIONS)
        assertTrue("Never set one from a guess" in GeminiDistilRequest.INSTRUCTIONS)
    }
}
