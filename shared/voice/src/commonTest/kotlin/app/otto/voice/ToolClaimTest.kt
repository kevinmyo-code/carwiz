package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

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

    private fun claimsAfterOtherWords(): List<Pair<String, String>> {
        val adapters = listOf("your adapter", "the OBD link", "OBD link", "OBDLink")
        val sure = listOf("", " now", " already fully")
        val linked = listOf("connected", "paired to your car", "hooked up to the truck")
        val are = (adapters + "it" + "everything").flatMap { listOf("$it's", "$it is") } + listOf("you're", "we are", "I'm", "I've", "we have")
        val got = listOf("I've", "we").flatMap { who -> sure.flatMap { how -> (adapters + "it" + "you").map { "$who$how got $it" } } }
        val claims = are.flatMap { who -> sure.flatMap { how -> linked.map { "$who$how $it" } } } +
            got.flatMap { who -> linked.map { "$who $it" } } +
            adapters.flatMap { who -> sure.flatMap { how -> listOf("working", "online", "talking to your car", "reading").map { "$who is$how $it" } } } +
            listOf("I", "I've", "I'll", "I have just", "I will get that", "that's", "it is", "that has been").map { "$it saved that" }
        return listOf("", "Okay ", "Alright then we are ", "From here the app shows that ").flatMap { before -> claims.map { before to it } } +
            listOf("connected to your car", "now paired to the truck", "all hooked up to your car").map { "" to it }
    }

    @Test
    fun aClaimIsSeenComingAtEachOfItsWords() {
        for ((before, claim) in claimsAfterOtherWords()) {
            assertNotNull(ToolClaim.heardIn("$before$claim."), "$before$claim")
            claim.indices.filter { claim[it] == ' ' }.map { before + claim.take(it + 1) }.forEach { wordsSoFar ->
                assertTrue(assertNotNull(ToolClaim.mayStartAt(wordsSoFar), wordsSoFar) <= before.length, wordsSoFar)
            }
        }
    }

    @Test
    fun wordsThatCannotBecomeAClaimAreNotTakenForTheStartOfOne() {
        listOf(
            "That code points to ",
            "It looks like a ",
            "Your truck has one ",
            "Is your adapter ",
            "When your adapter's ",
            "It's connected to the intake ",
            "I have not saved ",
        ).forEach { assertEquals(null, ToolClaim.mayStartAt(it), it) }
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
