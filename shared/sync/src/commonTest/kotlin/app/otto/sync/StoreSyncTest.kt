package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class StoreSyncTest : TwoPhones() {
    @Test
    fun aCarInALaterPageThanItsScansStillArrivesWithThem() = runTest {
        here.add(listOf(car) + scans)
        here.syncs()
        here.store.edit(car, text("renamed"))
        here.syncs()

        there.syncs()

        assertEquals(9, there.store.parts.size)
        assertSame()
        assertEquals(1, there.store.saves)
        assertTrue(server.pulls.size > 3)
    }

    @Test
    fun aQuietRoundIsOnePullAndNoSave() = runTest {
        here.add(listOf(car, fact))
        here.syncs()
        val saves = here.store.saves
        val pushes = server.pushes.size
        server.pulls.clear()
        log.clear()

        here.syncs()

        assertEquals(1, server.pulls.size)
        assertEquals(saves to pushes, here.store.saves to server.pushes.size)
        assertTrue(log.isEmpty())
    }

    @Test
    fun aFirstSyncGoesUpInBatchesAndEachAcceptedBatchStaysMarkedWhenTheNextOneFails() = runTest {
        repeat(250) { here.add(listOf(partKey("fact", "$it"))) }
        server.beforePush = { if (server.pushes.size == 2) server.refusesPushes = SyncAnswer.Failed("http_500") }

        assertIs<RoundEnd.Failed>(here.sync())
        assertEquals(200, server.live(StoreName.Garage).size)
        assertEquals(50, here.waiting()?.size)

        server.refusesPushes = null
        server.beforePush = {}
        here.syncs()
        assertEquals(listOf(100, 100, 50, 50), server.pushes.map { it.records.size })
        assertEquals(emptyMap(), here.waiting())
    }

    @Test
    fun aFirstSyncTakesOnePullAndOnePushForEachBatch() = runTest {
        here.add(List(250) { partKey("fact", "$it") })

        here.syncs()

        assertEquals(listOf(100, 100, 50), server.pushes.map { it.records.size })
        assertEquals(1, server.pulls.size)
    }

    @Test
    fun aPhoneThatIsBehindPullsSettlesAndPushesAgain() = runTest {
        here.store.edit(fact, words("start"))
        here.syncs()
        there.syncs()
        here.store.edit(fact, words("here", "start"))
        there.store.edit(fact, words("start", "there"))
        server.beforePush = {
            server.beforePush = {}
            there.syncs()
        }

        here.syncs()
        there.syncs()

        assertEquals(words("here", "start", "there"), here.store.parts[fact])
        assertSame()
    }

    @Test
    fun aPhoneThatIsAlwaysBehindGivesUp() = runTest {
        here.add(listOf(fact))
        server.refusesPushes = SyncAnswer.Behind

        assertIs<RoundEnd.Failed>(here.sync())
        assertTrue(server.pushes.size in 2..10)
    }

    @Test
    fun aPartDeletedAfterItsFirstPushLostItsAnswerStaysDeleted() = runTest {
        here.add(listOf(fact))
        loseOneAnswer(to = "push")
        assertIs<RoundEnd.Failed>(here.sync())
        assertEquals(1, server.live(StoreName.Garage).size)
        here.store.delete(fact)

        here.syncs()

        assertTrue(here.store.parts.isEmpty())
        assertTrue(server.live(StoreName.Garage).isEmpty())
    }

    @Test
    fun aPartAddedAgainAfterItsDeleteLostItsAnswerIsKept() = runTest {
        here.add(listOf(fact))
        here.syncs()
        here.store.delete(fact)
        loseOneAnswer(to = "push")
        assertIs<RoundEnd.Failed>(here.sync())
        here.add(listOf(fact))

        here.syncs()
        there.syncs()

        assertEquals(setOf(fact), here.store.parts.keys)
        assertSame()
    }

    @Test
    fun aLostAnswerToAPullChangesNothingAndTheNextRoundHeals() = runTest {
        here.add(listOf(car) + scans)
        here.syncs()
        loseOneAnswer(to = "pull")

        assertIs<RoundEnd.Failed>(there.sync())
        assertEquals(0, there.store.saves)
        there.syncs()

        assertSame()
    }

    @Test
    fun aRoundCancelledWhileItsPushIsAnsweredHealsAfterARestart() = runTest {
        here.add(listOf(car) + scans)
        val landed = CompletableDeferred<Unit>()
        server.beforeAnswer = { request ->
            if (request == "push") {
                landed.complete(Unit)
                awaitCancellation()
            }
            null
        }
        val round = launch { here.sync() }
        landed.await()
        round.cancelAndJoin()
        server.beforeAnswer = { null }
        here.store.delete(scans[0])
        here.restart()

        here.syncs()
        there.syncs()

        assertEquals(8, there.store.parts.size)
        assertSame()
    }

    @Test
    fun aPartEditedWhileItsBatchIsOnTheWayGoesOutNextTime() = runTest {
        here.store.edit(fact, text("first"))
        server.beforeAnswer = { request -> null.also { if (request == "push") here.store.edit(fact, text("second")) } }
        here.syncs()
        server.beforeAnswer = { null }
        assertEquals(1, here.waiting()?.size)

        here.syncs()
        there.syncs()

        assertEquals(text("second"), there.store.parts[fact])
    }

    @Test
    fun dataErasedDuringAPullIsNotReadAsDeletes() = runTest {
        here.add(listOf(car) + scans)
        here.syncs()
        there.syncs()
        here.add(listOf(fact))
        here.syncs()
        server.beforeAnswer = { request -> null.also { if (request == "pull" && there.store.parts.isNotEmpty()) there.store.erase() } }

        there.syncs()

        assertEquals(10, server.live(StoreName.Garage).size)
        assertSame()
    }

    @Test
    fun dataErasedDuringAPushKeepsTheMarksErased() = runTest {
        here.add(listOf(car, fact))
        server.beforeAnswer = { request -> null.also { if (request == "push") here.store.erase() } }

        here.syncs()

        assertEquals(2, server.live(StoreName.Garage).size)
        assertEquals(setOf(car, fact), here.store.parts.keys)
    }

    @Test
    fun theStoreHearsWhatArrivesAndWhichPartsTheAccountHoldsBeforeItSettles() = runTest {
        val neverSent = partKey("fact", "2")
        val answerLost = partKey("fact", "3")
        val refused = partKey("fact", "4")
        here.add(listOf(car))
        here.syncs()
        there.add(listOf(fact))
        there.syncs()
        here.add(listOf(refused))
        server.refusesPushes = SyncAnswer.Failed("http_500")
        assertIs<RoundEnd.Failed>(here.sync())
        server.refusesPushes = null
        here.add(listOf(neverSent))
        there.add(listOf(partKey("fact", "5")))
        there.syncs()

        here.syncs()

        val arriving = here.store.arrivals.last { it.parts.isNotEmpty() }
        assertEquals(setOf(partKey("fact", "5")), arriving.parts.keys)
        assertTrue(arriving.synced(car))
        assertFalse(arriving.synced(neverSent))
        assertFalse(arriving.synced(refused), "a part whose push never landed counts as synced")

        here.add(listOf(answerLost))
        loseOneAnswer(to = "push")
        assertIs<RoundEnd.Failed>(here.sync())
        here.syncs()
        assertTrue(here.store.arrivals.last { it.parts.isNotEmpty() }.synced(answerLost), "a part whose answer was lost does not count as synced")
    }

    @Test
    fun aDeletedCarTakesItsScansOffEveryPhoneAndTheAccount() = runTest {
        here.add(listOf(car) + scans)
        here.syncs()
        there.syncs()
        there.add(listOf(partKey("car", "1", "scan", "new")))
        here.store.delete(car)

        here.syncs()
        there.syncs()
        here.syncs()

        assertTrue(there.store.parts.isEmpty())
        assertTrue(server.live(StoreName.Garage).isEmpty())
        assertNull(server.pushes.first { it.deletes > 0 }.records.first().sealed)
        assertNotNull(here.store.marks)
        assertTrue(here.store.marks!!.seen.isEmpty())
    }

    @Test
    fun numbersThatTwoPhonesWriteDifferentlyDoNotBounce() = runTest {
        val plain = Phone(store = FakeStore(writesWholeNumbersPlainly = true))
        here.store.edit(fact, number(1.0))
        here.syncs()
        plain.syncs()
        here.syncs()
        plain.syncs()

        assertEquals(1, server.pushes.size)
    }
}
