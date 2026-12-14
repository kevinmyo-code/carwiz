package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MemoryGateTest {
    private val sent = listOf(userFact("Does their own oil changes", id = "u1"), openIssue("Squeal from the front brakes", id = "i1"), carFact("Parks outside", id = "c1"))

    private fun kept(vararg changes: MemoryChange) = MemoryGate.check(changes.toList(), sent, gtiId).kept

    @Test
    fun aCleanLearnReplaceAndResolvePass() {
        val changes = listOf(
            MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"),
            MemoryChange.Replace(MemoryId("c1"), "Parks in a garage now"),
            MemoryChange.Resolve(MemoryId("i1")),
        )
        assertEquals(changes, MemoryGate.check(changes, sent, gtiId).kept)
    }

    @Test
    fun anIdThatWasNotSentIsRefused() {
        assertEquals(emptyList(), kept(MemoryChange.Replace(MemoryId("other-car"), "Anything"), MemoryChange.Resolve(MemoryId("nope"))))
    }

    @Test
    fun textOverTheLimitIsRefused() {
        assertEquals(emptyList(), kept(MemoryChange.Learn(MemoryKind.AboutUser, "x".repeat(MemoryGate.MOST_CHARS + 1))))
    }

    @Test
    fun anExactDuplicateIsRefusedWhetherItIsKnownOrSentTwice() {
        val again = MemoryChange.Learn(MemoryKind.AboutCar, "Has winter tires")
        assertEquals(listOf(again), kept(MemoryChange.Learn(MemoryKind.AboutUser, "does their own oil changes "), again, again))
    }

    @Test
    fun aNumberThatLooksLikeACardAnAccountOrAPhoneIsRefusedButAMileageIsKept() {
        val mileage = MemoryChange.Learn(MemoryKind.AboutCar, "Had the timing belt done at 120,000 miles")
        val refused = listOf("4111 1111 1111 1111", "My account is 12345678", "Call me on (555) 123-4567").map { MemoryChange.Learn(MemoryKind.AboutUser, it) }
        assertEquals(listOf(mileage), kept(*(refused + mileage).toTypedArray()))
    }

    @Test
    fun changesPastTheLimitAreRefused() {
        val many = (1..7).map { MemoryChange.Learn(MemoryKind.AboutUser, "Fact $it") }
        assertEquals(many.take(MemoryGate.MOST_CHANGES), kept(*many.toTypedArray()))
    }

    @Test
    fun aCarMemoryFromACallWithNoCarIsRefusedButAUserFactPasses() {
        val user = MemoryChange.Learn(MemoryKind.AboutUser, "Drives a lot at night")
        assertEquals(listOf(user), MemoryGate.check(listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Rattle"), user), sent, car = null).kept)
    }

    @Test
    fun onlyAnOpenIssueCanBeResolvedAndOnlyOnce() {
        assertEquals(listOf<MemoryChange>(MemoryChange.Resolve(MemoryId("i1"))), kept(MemoryChange.Resolve(MemoryId("c1")), MemoryChange.Resolve(MemoryId("i1")), MemoryChange.Resolve(MemoryId("i1"))))
    }

    @Test
    fun aNoteWithALongNumberIsDropped() {
        assertNull(MemoryGate.note("Gave their phone, 555 123 4567"))
        assertEquals("Asked about a shake at speed", MemoryGate.note(" Asked about a shake at speed "))
    }
}
