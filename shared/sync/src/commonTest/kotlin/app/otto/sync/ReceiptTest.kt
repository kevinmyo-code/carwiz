package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ReceiptTest : TwoPhones() {
    private val lost = SyncAnswer.Failed("lost")

    private fun marks() = assertNotNull(here.store.marks)

    private fun facts(count: Int) = List(count) { partKey("fact", "$it") }

    @Test
    fun thePhoneWritesDownEachPushBeforeItSendsItAndClearsItWhenAnswered() = runTest {
        here.add(facts(1))
        val waiting = mutableListOf<List<SentPush>>()
        server.beforePush = { waiting += marks().unanswered }

        here.syncs()

        val push = waiting.single().single()
        assertEquals(marks().seen, push.records)
        assertEquals(mapOf(partKey("phone", marks().phone) to push.id), server.receipts(StoreName.Garage))
        assertEquals(emptyList(), marks().unanswered)
    }

    @Test
    fun aDeleteIsWrittenDownWithNoDigest() = runTest {
        here.add(listOf(fact))
        here.syncs()
        val id = marks().seen.keys.single()
        here.store.delete(fact)
        server.beforePush = { assertEquals(mapOf(id to null), marks().unanswered.single().records) }

        here.syncs()

        assertEquals(emptyMap(), marks().seen)
        assertEquals(2, server.pushes.size)
    }

    @Test
    fun severalBatchesCostOneWriteMoreThanTheirNumber() = runTest {
        here.syncs()
        here.add(facts(250))
        val saves = here.store.saves

        here.syncs()

        assertEquals(3, server.pushes.size)
        assertEquals(4, here.store.saves - saves)
    }

    @Test
    fun nothingIsSentWhenThePushCannotBeWrittenDown() = runTest {
        here.syncs()
        here.add(facts(1))
        here.store.canSave = false

        assertIs<RoundEnd.Failed>(here.sync())

        assertTrue(server.pushes.isEmpty())
    }

    @Test
    fun onlyTheNewestFiveUnansweredPushesAreKept() = runTest {
        here.add(facts(1))
        server.delivery = { lost }
        val sent = List(7) {
            assertIs<RoundEnd.Failed>(here.sync())
            marks().unanswered.last().id
        }

        assertEquals(sent.takeLast(5), marks().unanswered.map { it.id })
    }

    @Test
    fun aPushThatCanNoLongerLandIsNoLongerWaitedFor() = runTest {
        here.add(facts(1))
        server.delivery = { lost }
        assertIs<RoundEnd.Failed>(here.sync())
        here.store.delete(facts(1).single())
        here.syncs()
        assertEquals(1, marks().unanswered.size)
        server.delivery = { arrive -> arrive() }
        there.add(listOf(car))
        there.syncs()

        here.syncs()

        assertEquals(emptyList(), marks().unanswered)
    }

    @Test
    fun aReceiptIsNeverAPart() = runTest {
        here.add(facts(2))
        here.syncs()
        there.syncs()
        there.add(listOf(car))
        there.syncs()
        here.syncs()
        here.restart(build = "build-2")
        here.syncs()

        assertTrue((here.store.arrivals + there.store.arrivals).none { arriving -> arriving.parts.keys.any { it.names.first() == "phone" } })
        assertEquals(3, marks().seen.size)
        assertEquals(listOf("received=0", "received=2", "received=0", "received=1", "received=3"), log.map { line -> line.split(" ").first { "received" in it } })
        assertEquals(listOf("sent=2", "sent=0", "sent=1", "sent=0", "sent=0"), log.map { line -> line.split(" ").first { "sent=" in it } })
    }

    @Test
    fun theReceiptOfAnotherPhoneSaysNothingAboutThisPhonesPush() = runTest {
        here.add(facts(1))
        server.delivery = { lost }
        assertIs<RoundEnd.Failed>(here.sync())
        server.delivery = { arrive -> arrive() }
        there.add(listOf(car))
        there.syncs()

        here.syncs()
        there.syncs()

        assertEquals(setOf(car) + facts(1), there.store.parts.keys)
        assertNotEquals(marks().phone, there.store.marks?.phone)
    }

    @Test
    fun theFirstPushThatLandedIsKnownAmongSeveralWithNoAnswer() = runTest {
        here.add(facts(1))
        lateinit var land: () -> SyncAnswer<Long>
        server.delivery = { arrive -> lost.also { land = arrive } }
        assertIs<RoundEnd.Failed>(here.sync())
        here.store.edit(facts(1).single(), text("edited since"))
        server.delivery = { lost }
        assertIs<RoundEnd.Failed>(here.sync())
        assertIs<SyncAnswer.Done<Long>>(land())
        server.delivery = { arrive -> arrive() }

        here.syncs()
        there.syncs()

        assertEquals(mapOf(facts(1).single() to text("edited since")), there.store.parts)
        assertEquals(1, server.pushes.last().records.size)
    }
}
