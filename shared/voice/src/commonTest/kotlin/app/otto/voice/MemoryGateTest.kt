package app.otto.voice

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MemoryGateTest {
    private val sent = listOf(userFact("Does their own oil changes", id = "u1"), openIssue("Squeal from the front brakes", id = "i1"), carFact("Parks outside", id = "c1"))

    private fun gated(changes: List<MemoryChange>, car: CarId? = gtiId, note: String = "Asked about a shake") = MemoryGate.check(Distilled.Changes(note, changes), sent, car)

    private fun kept(vararg changes: MemoryChange) = gated(changes.toList()).kept

    private fun refused(vararg changes: MemoryChange) = gated(changes.toList()).refused

    @Test
    fun aCleanLearnReplaceAndResolvePass() {
        val changes = listOf(
            MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"),
            MemoryChange.Replace(MemoryId("c1"), "Parks in a garage now"),
            MemoryChange.Resolve(MemoryId("i1")),
        )
        assertEquals(changes, gated(changes).kept)
    }

    @Test
    fun anIdThatWasNotSentIsRefused() {
        assertEquals(emptyList(), kept(MemoryChange.Replace(MemoryId("other-car"), "Anything"), MemoryChange.Mentioned(MemoryId("gone")), MemoryChange.Resolve(MemoryId("nope"))))
    }

    @Test
    fun aKnownMemoryCanBeMentionedOnceWithItsTextUnchanged() {
        val mentioned = MemoryChange.Mentioned(MemoryId("i1"))
        assertEquals(listOf<MemoryChange>(mentioned), kept(mentioned, MemoryChange.Replace(MemoryId("i1"), "Squeal from the front brakes")))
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
    fun aVinInEitherCaseIsRefused() {
        val vins = listOf("My VIN is WVWZZZ1KZ6W612345", "vin wvwzzz1kz6w612345").map { MemoryChange.Learn(MemoryKind.AboutCar, it) }
        assertEquals(listOf("a VIN", "a VIN"), refused(*vins.toTypedArray()))
    }

    @Test
    fun aVinWrittenWithSpacesOrDashesIsRefused() {
        val vins = listOf("VIN 1HGCM 82633 A004352", "VIN 1HG-CM8-2633A-004352", "VIN 1 H G C M 8 2 6 3 3 A 0 0 4 3 5 2", "VIN 1HGCM  82633\nA004352", "VIN 1HGCM\u00A082633\tA004352").map { MemoryChange.Learn(MemoryKind.AboutCar, it) }
        assertEquals(List(vins.size) { "a VIN" }, refused(*vins.toTypedArray()))
    }

    @Test
    fun spacedLowercaseWordsBeforeAMileageAreNotAVin() {
        val facts = listOf("Replaced the brakes at 100000 miles", "Has a 12 V AGM battery from 2024 and 5W-30 oil").map { MemoryChange.Learn(MemoryKind.AboutCar, it) }
        assertEquals(facts, kept(*facts.toTypedArray()))
    }

    @Test
    fun aMacAddressInAnyShapeIsRefused() {
        val macs = listOf("Adapter is 00:1A:7D:DA:71:13", "Adapter is 00-1a-7d-da-71-13", "Adapter is 001A7DDA7113").map { MemoryChange.Learn(MemoryKind.AboutCar, it) }
        assertEquals(List(3) { "a MAC address" }, refused(*macs.toTypedArray()))
    }

    @Test
    fun ordinaryCarFactsWithLettersAndNumbersPass() {
        val facts = listOf(
            "Drives a 2019 Golf GTI with the DSG gearbox",
            "Uses 5W-30 synthetic oil",
            "Runs 225/40R18 winter tires",
            "Uses an OBDLink MX+ adapter",
            "Thinks the transmission is uncharacteristically slow",
        ).map { MemoryChange.Learn(MemoryKind.AboutCar, it) }
        assertEquals(facts, kept(*facts.toTypedArray()))
    }

    @Test
    fun changesPastTheLimitAreRefused() {
        val many = (1..7).map { MemoryChange.Learn(MemoryKind.AboutUser, "Fact $it") }
        assertEquals(many.take(MemoryGate.MOST_CHANGES), kept(*many.toTypedArray()))
    }

    @Test
    fun aCarMemoryFromACallWithNoCarIsRefusedButAUserFactPasses() {
        val user = MemoryChange.Learn(MemoryKind.AboutUser, "Drives a lot at night")
        assertEquals(listOf(user), gated(listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Rattle"), user), car = null).kept)
    }

    @Test
    fun onlyAnOpenIssueCanBeResolvedAndOnlyOnce() {
        assertEquals(listOf<MemoryChange>(MemoryChange.Resolve(MemoryId("i1"))), kept(MemoryChange.Resolve(MemoryId("c1")), MemoryChange.Resolve(MemoryId("i1")), MemoryChange.Resolve(MemoryId("i1"))))
    }

    @Test
    fun aNoteWithALongNumberIsDroppedAndItsRefusalIsReported() {
        val refused = gated(emptyList(), note = "Gave their phone, 555 123 4567")
        assertNull(refused.note)
        assertEquals(listOf("the note: a long number"), refused.refused)
        assertEquals("Asked about a shake at speed", gated(emptyList(), note = " Asked about a shake at speed ").note)
    }
}
