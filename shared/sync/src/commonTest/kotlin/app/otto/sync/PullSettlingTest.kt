package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonElement

class PullSettlingTest {
    private val seal = RecordSeal(FakeCipher(), ByteArray(32), StoreName.Garage)
    private val store = FakeStore()

    private val fact = partKey("fact", "1")
    private val car = partKey("car", "1")
    private val scan = partKey("car", "1", "scan", "9")
    private val old = words("old")
    private val mine = words("old", "mine")
    private val theirs = words("old", "theirs")
    private val both = words("mine", "old", "theirs")

    private val offered = ""

    private fun digest(key: PartKey, part: JsonElement) = seal.digest(key, part)

    private fun settle(
        here: Parts = emptyMap(),
        seen: Map<PartKey, String> = emptyMap(),
        live: Parts = emptyMap(),
        deleted: Set<PartKey> = emptySet(),
        unreadable: Set<PartKey> = emptySet(),
    ) = PullSettling(
        store, seal, here, seen.mapKeys { seal.id(it.key) },
        Arrived(live, deleted.map(seal::id).toSet(), unreadable.map(seal::id).toSet()),
    ).settle()

    private fun expect(settled: Settled, put: Parts = emptyMap(), remove: Set<PartKey> = emptySet(), after: Parts, seen: Map<PartKey, String>) {
        assertEquals(put, settled.put)
        assertEquals(remove, settled.remove)
        assertEquals(seen.mapKeys { seal.id(it.key) }, settled.seenAfter(after))
    }

    private fun waiting(after: Parts, settled: Settled) =
        unsent(store, seal, after, settled.seenAfter(after)).let { (it.changed + it.deleted).map { record -> record.id to record.digest } }

    @Test
    fun aRecordThatIsNewToThisPhoneIsTakenAndMarkedWithTheStoresOwnRendering() {
        val rendered = text("as the store writes it")

        expect(settle(live = mapOf(fact to theirs)), put = mapOf(fact to theirs), after = mapOf(fact to rendered), seen = mapOf(fact to digest(fact, rendered)))
    }

    @Test
    fun aRecordThatTheStoreDidNotPlaceGetsNoMark() {
        val settled = settle(live = mapOf(fact to theirs))

        expect(settled, put = mapOf(fact to theirs), after = emptyMap(), seen = emptyMap())
        assertTrue(waiting(emptyMap(), settled).isEmpty())
    }

    @Test
    fun aPartDeletedHereStaysDeletedAndItsDeleteGoesOut() {
        for (mark in listOf(digest(fact, old), offered)) {
            val settled = settle(seen = mapOf(fact to mark), live = mapOf(fact to theirs))

            assertTrue(settled.put.isEmpty())
            assertEquals(listOf(seal.id(fact) to null), waiting(emptyMap(), settled))
        }
    }

    @Test
    fun aPartUnchangedHereBecomesTheirs() {
        val settled = settle(here = mapOf(fact to old), seen = mapOf(fact to digest(fact, old)), live = mapOf(fact to theirs))

        expect(settled, put = mapOf(fact to theirs), after = mapOf(fact to theirs), seen = mapOf(fact to digest(fact, theirs)))
    }

    @Test
    fun aPartEditedHereMergesWithMineAsTheNewerOneAndGoesOut() {
        for (mark in listOf(digest(fact, old), offered)) {
            val settled = settle(here = mapOf(fact to mine), seen = mapOf(fact to mark), live = mapOf(fact to theirs))

            expect(settled, put = mapOf(fact to both), after = mapOf(fact to both), seen = mapOf(fact to digest(fact, theirs)))
            assertEquals(listOf(seal.id(fact) to digest(fact, both)), waiting(mapOf(fact to both), settled))
        }
        val text = settle(here = mapOf(fact to text("mine")), seen = mapOf(fact to digest(fact, old)), live = mapOf(fact to text("theirs")))
        assertEquals(mapOf(fact to digest(fact, text("theirs"))).mapKeys { seal.id(it.key) }, text.seenAfter(mapOf(fact to text("mine"))))
    }

    @Test
    fun aPartWithNoMarkMergesWithTheirsAsTheNewerOne() {
        val settled = settle(here = mapOf(fact to text("mine")), live = mapOf(fact to text("theirs")))

        expect(settled, put = mapOf(fact to text("theirs")), after = mapOf(fact to text("theirs")), seen = mapOf(fact to digest(fact, text("theirs"))))
    }

    @Test
    fun aMergeThatEqualsTheirsDoesNotGoOutEvenWhenTheStoreWritesItDifferently() {
        val settled = settle(here = mapOf(fact to text("mine")), live = mapOf(fact to number(1.0)))
        val rendered = text("one")

        assertTrue(waiting(mapOf(fact to rendered), settled).isEmpty())
    }

    @Test
    fun theSamePartOnBothSidesIsInStep() {
        val settled = settle(here = mapOf(fact to old), live = mapOf(fact to old))

        expect(settled, after = mapOf(fact to old), seen = mapOf(fact to digest(fact, old)))
    }

    @Test
    fun aDeletedRecordRemovesAPartThatWasInStepEvenWhenItWasEdited() {
        for (here in listOf(old, mine)) {
            val settled = settle(here = mapOf(fact to here), seen = mapOf(fact to digest(fact, old)), deleted = setOf(fact))

            expect(settled, remove = setOf(fact), after = emptyMap(), seen = emptyMap())
        }
    }

    @Test
    fun aDeletedRecordDoesNotRemoveAPartTheAccountNeverConfirmed() {
        for (seen in listOf(emptyMap(), mapOf(fact to offered))) {
            val settled = settle(here = mapOf(fact to mine), seen = seen, deleted = setOf(fact))

            expect(settled, after = mapOf(fact to mine), seen = mapOf(fact to offered))
            assertEquals(listOf(seal.id(fact) to digest(fact, mine)), waiting(mapOf(fact to mine), settled))
        }
    }

    @Test
    fun aDeletedRecordForAPartDeletedHereDropsTheMark() {
        for (mark in listOf(digest(fact, old), offered)) {
            expect(settle(seen = mapOf(fact to mark), deleted = setOf(fact)), after = emptyMap(), seen = emptyMap())
        }
    }

    @Test
    fun aNewPartIsMarkedAsOfferedBeforeItIsSent() {
        val settled = settle(here = mapOf(fact to mine))

        expect(settled, after = mapOf(fact to mine), seen = mapOf(fact to offered))
        assertEquals(listOf(seal.id(fact) to digest(fact, mine)), waiting(mapOf(fact to mine), settled))
    }

    @Test
    fun aPartThisAppCannotReadIsLeftAloneOnBothSidesUntilItCan() {
        val newer = format(2, "newer app")
        for (seen in listOf(emptyMap(), mapOf(fact to digest(fact, old)), mapOf(fact to digest(fact, mine)), mapOf(fact to offered))) {
            val held = settle(here = mapOf(fact to mine), seen = seen, live = mapOf(fact to newer))
            assertTrue(held.put.isEmpty())
            assertTrue(waiting(mapOf(fact to mine), held).isEmpty())
            assertTrue(waiting(mapOf(fact to text("edited again")), held).isEmpty())
        }
    }

    @Test
    fun aRecordThatDoesNotOpenLeavesThePartHereAloneAndIsNotOverwritten() {
        val settled = settle(here = mapOf(fact to mine), seen = mapOf(fact to digest(fact, old)), unreadable = setOf(fact))

        assertTrue(settled.put.isEmpty() && settled.remove.isEmpty())
        assertTrue(waiting(mapOf(fact to mine), settled).isEmpty())
    }

    @Test
    fun aCarAndItsScanArriveTogetherInAnyOrder() {
        val live = linkedMapOf(scan to theirs, car to old)

        val settled = settle(live = live)

        assertEquals(listOf(car, scan), settled.put.keys.toList())
    }

    @Test
    fun aScanForACarDeletedHereIsNotPlacedAndItsDeleteGoesOut() {
        val settled = settle(seen = mapOf(car to digest(car, old)), live = mapOf(scan to theirs))

        assertTrue(settled.put.isEmpty())
        assertEquals(setOf(seal.id(car) to null, seal.id(scan) to null), waiting(emptyMap(), settled).toSet())
    }

    @Test
    fun aScanForACarThisPhoneHasNeverSeenIsNeitherPlacedNorMarked() {
        expect(settle(live = mapOf(scan to theirs)), after = emptyMap(), seen = emptyMap())
    }

    @Test
    fun aDeletedCarTakesItsScansAndTheirDeletesGoOutUnlessTheyArrivedToo() {
        val other = partKey("car", "1", "scan", "10")
        val unsynced = partKey("car", "1", "scan", "11")
        val arriving = partKey("car", "1", "scan", "12")
        val elsewhere = partKey("car", "2")
        val here = mapOf(car to old, scan to old, other to old, unsynced to old, elsewhere to old)
        val seen = mapOf(car to digest(car, old), scan to digest(scan, old), other to digest(other, old), elsewhere to digest(elsewhere, old))

        val settled = settle(here, seen, live = mapOf(arriving to theirs), deleted = setOf(car, other))

        assertTrue(settled.put.isEmpty())
        assertEquals(setOf(car, scan, other, unsynced), settled.remove)
        assertEquals(setOf(seal.id(scan) to null, seal.id(arriving) to null), waiting(mapOf(elsewhere to old), settled).toSet())
    }

    @Test
    fun aCarTheAccountNeverConfirmedKeepsItsScansWhenADeletedRecordArrives() {
        val settled = settle(here = mapOf(car to old, scan to old), seen = mapOf(car to offered), deleted = setOf(car))

        assertTrue(settled.remove.isEmpty())
    }

    @Test
    fun aPartAddedAgainAfterItsDeleteWasSentSurvivesTheEchoOfThatDelete() {
        val deletedHere = settle(seen = mapOf(fact to digest(fact, old))).seenAfter(emptyMap())
        val echoed = PullSettling(store, seal, mapOf(fact to old), deletedHere, Arrived(emptyMap(), setOf(seal.id(fact)), emptySet())).settle()

        assertTrue(echoed.remove.isEmpty())
        assertEquals(listOf(seal.id(fact) to digest(fact, old)), waiting(mapOf(fact to old), echoed))
    }
}
