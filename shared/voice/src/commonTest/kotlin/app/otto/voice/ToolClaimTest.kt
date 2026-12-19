package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ToolClaimTest {
    @Test
    fun saidClaimsAreHeardByKind() {
        val claims = mapOf(
            "Your adapter's connected." to ToolClaim.AdapterConnected,
            "It's connected." to ToolClaim.AdapterConnected,
            "You\u2019re connected." to ToolClaim.AdapterConnected,
            "The adapter is paired." to ToolClaim.AdapterConnected,
            "Your adapter is working." to ToolClaim.AdapterConnected,
            "I've got it connected." to ToolClaim.AdapterConnected,
            "We're now hooked up to your car." to ToolClaim.AdapterConnected,
            " connected to your car." to ToolClaim.AdapterConnected,
            "It's connected to your car." to ToolClaim.AdapterConnected,
            "Okay, I noted that." to ToolClaim.Saved,
            "Got it, I have that saved." to ToolClaim.Saved,
            "That's saved." to ToolClaim.Saved,
            "I've updated your car details." to ToolClaim.Saved,
        )
        claims.forEach { (clause, kind) -> assertEquals(kind, ToolClaim.heardIn(clause), clause) }
    }

    @Test
    fun questionsConditionalsAndDenialsAreNotClaims() {
        listOf(
            "Is your adapter connected?",
            "Is your adapter connected,",
            "Did it connect?",
            "Once it's connected,",
            "When it connects,",
            "Make sure it's connected.",
            "It's not connected.",
            "Your adapter isn't connected yet.",
            "It's disconnected.",
            "That sensor is connected to the intake.",
            "Let's get your adapter connected.",
            "I have not saved anything.",
            "I've never saved that.",
            "If I've saved it,",
            "A 2.4 liter is a solid engine.",
        ).forEach { assertEquals(null, ToolClaim.heardIn(it), it) }
    }

    @Test
    fun aSaveClaimIsBackedOnlyByAToolCallInThisTurn() {
        val tools = FakeCarTools()
        val earlierTurn = listOf(ModelMessage.UserSaid("Oil changed today."), ModelMessage.ToolCalled(ModelEvent.ToolCall("log_service", emptyMap())), ModelMessage.ToolAnswered("log_service", "Saved."))
        assertEquals(true, ToolClaim.Saved.backed(tools, earlierTurn))
        assertEquals(false, ToolClaim.Saved.backed(tools, earlierTurn + ModelMessage.UserSaid("It's the 2.4.")))
    }

    @Test
    fun anAdapterClaimIsBackedOnlyByAnAdapterConnectedNow() {
        listOf(AdapterSeen.Never, AdapterSeen.Before, AdapterSeen.Unknown).forEach {
            assertEquals(false, ToolClaim.AdapterConnected.backed(FakeCarTools(adapter = it), emptyList()), it.toString())
        }
        assertEquals(true, ToolClaim.AdapterConnected.backed(FakeCarTools(adapter = obdLinkConnected), emptyList()))
    }
}
