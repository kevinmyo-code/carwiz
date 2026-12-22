package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class LostAnswerTest : TwoPhones() {
    private val new = partKey("fact", "new")
    private val newToo = partKey("fact", "new too")
    private val edited = partKey("fact", "edited")
    private val editedToo = partKey("fact", "edited too")
    private val deleted = partKey("fact", "deleted")
    private val lost = SyncAnswer.Failed("lost")

    private suspend fun whatTheOtherPhoneThenDoesHolds(mishap: suspend () -> Unit) {
        here.add(listOf(edited, editedToo, deleted))
        here.syncs()
        there.syncs()
        here.add(listOf(new, newToo))
        here.store.edit(edited, text("edited here"))
        here.store.edit(editedToo, text("edited here"))
        here.store.delete(deleted)

        mishap()
        server.beforeAnswer = { null }
        server.delivery = { arrive -> arrive() }
        there.syncs()
        assertEquals(setOf(edited, editedToo, new, newToo), there.store.parts.keys)
        there.store.edit(new, text("then edited there"))
        there.store.edit(edited, text("then edited there"))
        there.store.delete(newToo)
        there.store.delete(editedToo)
        there.store.edit(deleted, text("added again there"))
        there.syncs()

        here.syncs()
        there.syncs()

        val expected = mapOf(edited to text("then edited there"), new to text("then edited there"), deleted to text("added again there"))
        assertEquals(expected, there.store.parts)
        assertSame()
    }

    private suspend fun fails() = assertIs<RoundEnd.Failed>(here.sync())

    @Test
    fun afterAPushThatLandedAndLostItsAnswer() = runTest {
        whatTheOtherPhoneThenDoesHolds {
            loseOneAnswer(to = "push")
            fails()
        }
    }

    @Test
    fun afterAPushThatLandsLate() = runTest {
        whatTheOtherPhoneThenDoesHolds {
            lateinit var land: () -> SyncAnswer<Long>
            server.delivery = { arrive -> lost.also { land = arrive } }
            fails()
            server.delivery = { lost }
            fails()
            assertIs<SyncAnswer.Done<Long>>(land())
        }
    }

    @Test
    fun afterAPushThatWasSentTwice() = runTest {
        whatTheOtherPhoneThenDoesHolds {
            server.delivery = { arrive -> arrive().let { arrive() } }
            here.syncs()
        }
    }

    @Test
    fun afterAPushThatWasSentTwiceAndWhoseRoundThenLostTheNetwork() = runTest {
        whatTheOtherPhoneThenDoesHolds {
            server.delivery = { arrive -> arrive().let { arrive() } }
            var pulls = 0
            server.beforeAnswer = { request -> lost.takeIf { request == "pull" && ++pulls == 2 } }
            fails()
        }
    }

    @Test
    fun afterARoundThatWasCancelledDuringItsPush() = runTest {
        whatTheOtherPhoneThenDoesHolds {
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
        }
    }

    @Test
    fun afterAProcessThatDiedBetweenTheAnswerAndTheSave() = runTest {
        whatTheOtherPhoneThenDoesHolds {
            server.beforePush = { here.store.canSave = false }
            fails()
            server.beforePush = {}
            here.store.canSave = true
            here.restart()
        }
    }

    @Test
    fun afterAnAppUpdateBetweenThePushAndTheNextPull() = runTest {
        whatTheOtherPhoneThenDoesHolds {
            loseOneAnswer(to = "push")
            fails()
            here.restart(build = "build-2")
        }
    }

    @Test
    fun afterSeveralBatchesWithALostAnswerInTheMiddle() = runTest {
        val facts = List(250) { partKey("fact", "$it") }
        here.add(facts)
        server.delivery = { arrive -> arrive().let { if (server.pushes.size == 2) lost else it } }
        fails()
        there.syncs()
        assertEquals(200, there.store.parts.size)
        val gone = listOf(there.store.parts.keys.first(), there.store.parts.keys.last())
        gone.forEach(there.store::delete)
        there.syncs()

        here.syncs()
        there.syncs()

        assertEquals(facts.toSet() - gone.toSet(), there.store.parts.keys)
        assertSame()
    }

    @Test
    fun aPushThatNeverLandedGoesOutAgainAfterTheOtherPhoneMovedOn() = runTest {
        here.add(listOf(edited))
        here.syncs()
        there.syncs()
        here.add(listOf(new))
        here.store.edit(edited, text("edited here"))
        server.delivery = { lost }
        fails()
        server.delivery = { arrive -> arrive() }
        there.store.edit(edited, text("edited there before"))
        there.add(listOf(new, newToo))
        there.syncs()
        there.store.delete(new)
        there.syncs()

        here.syncs()
        there.syncs()

        assertEquals(mapOf(edited to text("edited here"), new to text("fact, new"), newToo to text("fact, new too")), there.store.parts)
        assertSame()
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
}
