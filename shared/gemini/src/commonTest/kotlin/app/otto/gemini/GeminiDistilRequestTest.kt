package app.otto.gemini

import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.voice.Distilled
import app.otto.voice.IssueState
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryId
import app.otto.voice.MemoryKind
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastLine
import app.otto.voice.Remembered
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiDistilRequestTest {
    private val at = Instant.parse("2026-12-15T09:00:00Z")
    private val gti = CarId("gti")

    private fun said(who: Who, text: String) = PastLine.Said(who, text, 1.seconds)

    private fun call(lines: List<PastLine>, garageCar: PastCallCar = PastCallCar.Own(gti)) = PastCall(at, "GTI", 3.minutes, lines, garageCar = garageCar)

    private fun asked(call: PastCall, known: List<Remembered> = emptyList()): String {
        val contents = GeminiDistilRequest.body(call, known, emptyList()).getValue("contents").jsonArray.single().jsonObject
        return contents.getValue("parts").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content
    }

    @Test
    fun aShortCallIsSentWholeWithEachSpeakerNamed() {
        val sent = GeminiDistilRequest.transcript(listOf(said(Who.User, "It shakes"), said(Who.Otto, "Since when?"), PastLine.PhotoSent(2.seconds)))
        assertEquals("User: It shakes\nOtto: Since when?\nUser: [sent a photo]", sent)
    }

    @Test
    fun pastTheCapOttosLinesGoFirstThenTheUsersOldest() {
        val long = "x".repeat(5_000)
        val lines = listOf(said(Who.User, "a$long"), said(Who.Otto, "b$long"), said(Who.User, "c$long"), said(Who.Otto, "d$long"), said(Who.User, "e$long"), said(Who.User, "f$long"))
        val sent = GeminiDistilRequest.transcript(lines)
        assertTrue(sent.length <= GeminiDistilRequest.TRANSCRIPT_CHARS, "${sent.length}")
        assertEquals(listOf("User: c", "User: e", "User: f"), sent.lines().map { it.take(7) })
    }

    @Test
    fun theRequestNamesTheCarAndEachKnownMemoryById() {
        val issue = Remembered.OpenIssue(MemoryId("1-0"), "Shakes above 60 mph", at, setOf(at), gti, IssueState.Open)
        val fixed = Remembered.OpenIssue(MemoryId("1-1"), "Brakes squeal", at, setOf(at), gti, IssueState.Resolved(at))
        val text = asked(call(listOf(said(Who.User, "Still shaking"))), listOf(issue, fixed))
        assertTrue("Car: GTI" in text, text)
        assertTrue("- id 1-0, issue: Shakes above 60 mph" in text, text)
        assertTrue("- id 1-1, issue, resolved: Brakes squeal" in text, text)
        assertTrue("User: Still shaking" in text, text)
    }

    @Test
    fun aCallOnNoGarageCarSaysSo() {
        val text = asked(call(listOf(said(Who.User, "My friend's car")), garageCar = PastCallCar.NoCar))
        assertTrue("Car: none in the garage" in text, text)
        assertFalse("GTI" in text, text)
    }

    @Test
    fun theInstructionsKeepToCarTopics() {
        assertTrue("Keep only car topics" in GeminiDistilRequest.INSTRUCTIONS)
        assertTrue("Never keep a name" in GeminiDistilRequest.INSTRUCTIONS)
    }

    @Test
    fun everyActionInTheAnswerBecomesItsChange() {
        val answer = GeminiDistilAnswer.of(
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
        assertNull(GeminiDistilAnswer.of("""{"note": "n"}"""))
        assertNull(GeminiDistilAnswer.of("""[]"""))
    }

    @Test
    fun aNameOrADeclineInTheAnswerBecomesTheUsersName() {
        assertEquals(UserName.Known("Sam"), GeminiDistilAnswer.of("""{"note": "n", "changes": [], "user_name": " Sam "}""")?.name)
        assertEquals(UserName.Declined, GeminiDistilAnswer.of("""{"note": "n", "changes": [], "name_declined": true}""")?.name)
        assertNull(GeminiDistilAnswer.of("""{"note": "n", "changes": []}""")?.name)
        assertNull(GeminiDistilAnswer.of("""{"note": "n", "changes": [], "user_name": "${"x".repeat(UserName.MOST_CHARS + 1)}"}""")?.name)
    }

    @Test
    fun theDistilAsksForTheNameOnlyWhenOttoAskedOrTheUserChangedIt() {
        assertTrue("\"user_name\" is only for when Otto asked what to call the user" in GeminiDistilRequest.INSTRUCTIONS)
    }
}
