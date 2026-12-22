package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class StoreRefusalsTest : TwoPhones() {
    @Test
    fun aNewKeyStartsOverAndKeepsWhatBothSidesHave() = runTest {
        here.add(listOf(car, fact))
        here.syncs()
        server.forgetEverything()
        server.keyId = "key-2"

        here.syncs()

        assertEquals(setOf(car, fact), here.store.parts.keys)
        assertEquals("key-2", here.store.marks?.keyId)
        assertEquals(2, server.live(StoreName.Garage).size)
        assertEquals(2, server.keysAsked)
    }

    @Test
    fun aLineShorterThanThisPhonesMarksStartsOverUnderTheSameKey() = runTest {
        here.add(listOf(car))
        here.syncs()
        here.add(listOf(fact))
        here.syncs()
        server.dropNewest(StoreName.Garage)

        here.syncs()
        there.syncs()

        assertEquals(setOf(car, fact), there.store.parts.keys)
        assertSame()
    }

    @Test
    fun aShorterLineIsAlsoNoticedByAPhoneThatPullsEverythingAfterAnUpdate() = runTest {
        here.add(listOf(car))
        here.syncs()
        here.add(listOf(fact))
        here.syncs()
        server.dropNewest(StoreName.Garage)
        here.restart(build = "build-2")

        here.syncs()

        assertEquals(setOf(car, fact), here.store.parts.keys)
        assertEquals(2, server.live(StoreName.Garage).size)
    }

    @Test
    fun aPhoneUpdatedAfterTheLineWentBackStillTellsTheBackendHowFarItGot() = runTest {
        here.add(listOf(car))
        here.syncs()
        here.add(listOf(fact))
        here.syncs()
        val head = server.newest(StoreName.Garage)
        server.dropNewest(StoreName.Garage)
        here.restart(build = "build-2")
        server.pulls.clear()

        here.syncs()

        assertTrue(StoreName.Garage to head in server.pulls)
    }

    @Test
    fun aBackendThatAlwaysSaysStartOverIsAFailure() = runTest {
        here.add(listOf(fact))
        server.beforeAnswer = { request -> SyncAnswer.StartOver.takeIf { request == "pull" } }

        assertIs<RoundEnd.Failed>(here.sync())
        assertEquals(2, server.keysAsked)
        assertEquals(setOf(fact), here.store.parts.keys)
    }

    @Test
    fun marksOfAnotherAccountSendNothingAndOnlyNoteThatItIsSignedOut() = runTest {
        here.add(listOf(fact))
        here.syncs()
        here.add(listOf(car))
        val kept = here.store.kept
        server.forgetEverything()
        server.pulls.clear()
        server.pushes.clear()
        server.account = "user-2"
        server.keyId = "key-2"
        here.restart()

        assertEquals(RoundEnd.AnotherAccount, here.sync())

        assertEquals(kept.parts to kept.marks?.copy(signedOut = true), here.store.parts to here.store.marks)
        assertTrue(server.pulls.isEmpty() && server.pushes.isEmpty())
        assertEquals(emptyMap(), here.waiting())
    }

    @Test
    fun aFullAccountStillPullsAndKeepsWhatDidNotFitWaiting() = runTest {
        server.mostLive = 2
        here.add(listOf(car))
        here.syncs()
        there.syncs()
        there.add(listOf(fact))
        there.syncs()
        here.add(listOf(partKey("fact", "2")))

        assertEquals(RoundEnd.Full, here.sync())

        assertTrue(fact in here.store.parts)
        assertEquals(1, here.waiting()?.size)
    }

    @Test
    fun deletesStillReachAFullAccountAndMakeRoomInTheSameRound() = runTest {
        val old = List(100) { partKey("fact", "old $it") }
        val new = List(100) { partKey("fact", "new $it") }
        server.mostLive = 100
        here.add(old)
        here.syncs()
        here.add(new)
        assertEquals(RoundEnd.Full, here.sync())
        old.forEach(here.store::delete)

        here.syncs()
        there.syncs()

        assertEquals(new.toSet(), there.store.parts.keys)
    }

    @Test
    fun whatDidNotFitIsNotSentAgainUntilThisPhoneOrTheAccountChanges() = runTest {
        server.mostLive = 1
        there.add(listOf(car))
        there.syncs()
        here.add(listOf(fact))
        assertEquals(RoundEnd.Full, here.sync())
        val pushes = server.pushes.size

        repeat(3) { assertEquals(RoundEnd.Full, here.sync()) }
        assertEquals(pushes, server.pushes.size)

        here.store.edit(fact, text("edited"))
        assertEquals(RoundEnd.Full, here.sync())
        assertEquals(pushes + 1, server.pushes.size)

        there.store.delete(car)
        there.syncs()
        here.syncs()
        assertEquals(emptyMap(), here.waiting())
    }

    @Test
    fun aSaveThatFailsIsAFailureAndTheNextRoundHeals() = runTest {
        here.add(listOf(car, fact))
        here.store.canSave = false
        assertIs<RoundEnd.Failed>(here.sync())
        assertTrue(server.pushes.isEmpty())

        here.store.canSave = true
        server.beforePush = { here.store.canSave = false }
        assertIs<RoundEnd.Failed>(here.sync())
        here.store.canSave = true
        server.beforePush = {}
        here.syncs()

        assertEquals(emptyMap(), here.waiting())
        assertEquals(1, server.pushes.size)
    }

    @Test
    fun aStoreThatCannotBeReadIsAFailureThatAsksTheBackendForNothingMore() = runTest {
        here.store.canRead = false

        assertIs<RoundEnd.Failed>(here.sync())
        assertTrue(server.pulls.isEmpty())
    }

    @Test
    fun aPartThatIsTooLargeStaysHereAndDoesNotCountAsWaiting() = runTest {
        here.store.edit(fact, text("x".repeat(200_000)))
        here.add(listOf(car))

        here.syncs()
        here.syncs()

        assertEquals(1, server.live(StoreName.Garage).size)
        assertEquals(1, server.pushes.size)
        assertEquals(emptyMap(), here.waiting())
        assertTrue(log.all { "too_large=1" in it })
    }

    @Test
    fun aRecordAnOlderAppCannotReadIsLeftAloneAndPickedUpAfterAnUpdate() = runTest {
        val newerApp = Phone(store = FakeStore(readsFormat = 2))
        val both = partKey("fact", "2")
        here.add(listOf(both))
        here.syncs()
        newerApp.syncs()
        newerApp.store.edit(fact, format(2, "only the newer app"))
        newerApp.store.edit(both, format(2, "changed by the newer app"))
        newerApp.syncs()
        val account = server.live(StoreName.Garage)

        here.syncs()
        here.store.edit(both, text("edited on the older app"))
        here.syncs()
        assertEquals(setOf(both), here.store.parts.keys)
        assertEquals(account, server.live(StoreName.Garage))
        assertEquals(emptyMap(), here.waiting())

        here.store.readsFormat = 2
        here.restart(build = "build-2")
        here.syncs()

        assertEquals(format(2, "only the newer app"), here.store.parts[fact])
        assertEquals(text("edited on the older app"), here.store.parts[both])
    }

    @Test
    fun aRecordThatDoesNotOpenIsCountedAndNeverNamed() = runTest {
        here.add(listOf(fact))
        here.syncs()
        val id = server.live(StoreName.Garage).keys.single()
        server.append(StoreName.Garage, listOf(SealedRecord(id, ByteArray(60) { 2 })))

        there.syncs()

        assertTrue(there.store.parts.isEmpty())
        assertTrue("unreadable=1" in log.last())
        assertTrue(log.none { id in it || "fact" in it || "key-1" in it || "user-1" in it })
    }

    @Test
    fun marksThatHoldOnlyTheAccountStartOverForIt() = runTest {
        here.add(listOf(car, fact))
        here.syncs()
        there.add(listOf(partKey("fact", "2")))
        there.store.keepsOnly(SyncMarks(server.account))

        there.syncs()
        here.syncs()

        assertEquals(setOf(car, fact, partKey("fact", "2")), there.store.parts.keys)
        assertSame()
    }

    @Test
    fun marksWithNoReadableOwnerSendNothing() = runTest {
        here.add(listOf(fact))
        here.store.keepsOnly(SyncMarks.OwnerUnknown)

        assertEquals(RoundEnd.AnotherAccount, here.sync())
        assertTrue(server.pulls.isEmpty() && server.pushes.isEmpty())
    }

    @Test
    fun startingOverKeepsTheAccountThatTheDataBelongsTo() = runTest {
        here.add(listOf(fact))
        here.syncs()
        server.beforeAnswer = { request -> SyncAnswer.StartOver.takeIf { request == "pull" } }
        assertIs<RoundEnd.Failed>(here.sync())
        server.beforeAnswer = { null }
        server.forgetEverything()
        server.account = "user-2"
        server.keyId = "key-2"

        assertEquals(RoundEnd.AnotherAccount, here.sync())
        assertTrue(server.live(StoreName.Garage).isEmpty())
    }

    @Test
    fun aWrongKeyUnderTheRightIdSendsNothingAndTheNextRoundAsksForTheKeyAgain() = runTest {
        here.add(listOf(car, fact))
        here.syncs()
        there.syncs()
        val account = server.live(StoreName.Garage)
        here.add(listOf(partKey("fact", "2")))
        here.restart()
        server.pulls.clear()
        server.pushes.clear()
        server.wrongKey = ByteArray(32) { 7 }

        assertEquals(RoundEnd.WrongKey, here.sync())
        assertTrue(server.pulls.isEmpty() && server.pushes.isEmpty())
        assertEquals(account, server.live(StoreName.Garage))

        server.wrongKey = null
        here.syncs()
        there.syncs()
        assertEquals(3, there.store.parts.size)
        assertSame()
    }
}
