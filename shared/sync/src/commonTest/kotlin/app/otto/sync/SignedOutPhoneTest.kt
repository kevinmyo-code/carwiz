package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SignedOutPhoneTest : TwoPhones() {
    private val other = partKey("fact", "2")
    private val lost = SyncAnswer.Failed("lost")

    private fun marks() = assertNotNull(here.store.marks)

    private suspend fun bothHold(keys: List<PartKey>) {
        here.add(keys)
        here.syncs()
        there.syncs()
    }

    @Test
    fun whatWasDeletedWhileSignedOutComesBackAndStaysOnTheOtherPhone() = runTest {
        bothHold(listOf(car, scans[0], fact))
        here.signsOut()
        here.store.delete(car)
        here.store.delete(fact)

        here.syncs()
        there.syncs()

        assertEquals(setOf(car, scans[0], fact), here.store.parts.keys)
        assertSame()
        assertEquals(1, server.pushes.size)
    }

    @Test
    fun whatWasEditedOrAddedWhileSignedOutGoesOutAndWhatTheOtherPhoneDeletedGoes() = runTest {
        bothHold(listOf(fact, other))
        here.signsOut()
        here.store.edit(fact, text("edited while signed out"))
        here.add(listOf(car))
        there.store.delete(other)
        there.syncs()

        here.syncs()
        there.syncs()

        assertEquals(mapOf(fact to text("edited while signed out"), car to text("car, 1")), there.store.parts)
        assertSame()
    }

    @Test
    fun theFirstRoundTakesANewPhoneIdAndClearsTheFlagAndADeleteAfterItGoesOut() = runTest {
        bothHold(listOf(fact))
        val before = marks()
        here.signsOut()
        assertEquals(before.copy(signedOut = true), marks())
        here.syncs()

        assertEquals(before.copy(phone = marks().phone), marks())
        assertNotEquals(before.phone, marks().phone)
        here.store.delete(fact)
        here.syncs()
        there.syncs()
        assertTrue(there.store.parts.isEmpty())
    }

    @Test
    fun aFirstRoundThatFailsBeforeItSettlesKeepsTheFlag() = runTest {
        bothHold(listOf(fact))
        here.signsOut()
        here.store.delete(fact)
        loseOneAnswer(to = "pull")
        assertIs<RoundEnd.Failed>(here.sync())
        assertTrue(marks().signedOut)
        here.store.canSave = false
        assertIs<RoundEnd.Failed>(here.sync())
        here.store.canSave = true
        assertTrue(marks().signedOut)

        here.syncs()

        assertEquals(setOf(fact), here.store.parts.keys)
    }

    @Test
    fun aPushThatLostItsAnswerBeforeTheSignOutIsStillKnown() = runTest {
        bothHold(listOf(fact))
        here.add(listOf(other))
        here.store.edit(fact, text("edited here"))
        loseOneAnswer(to = "push")
        assertIs<RoundEnd.Failed>(here.sync())
        here.signsOut()
        there.syncs()
        there.store.delete(other)
        there.store.edit(fact, text("then edited there"))
        there.syncs()

        here.syncs()
        there.syncs()

        assertEquals(mapOf(fact to text("then edited there")), there.store.parts)
        assertSame()
    }

    @Test
    fun aPushOnItsWaySinceBeforeTheSignOutCanNoLongerLandAfterTheFirstRound() = runTest {
        bothHold(listOf(fact))
        here.store.edit(fact, text("edited here"))
        lateinit var land: () -> SyncAnswer<Long>
        server.delivery = { arrive -> lost.also { land = arrive } }
        assertIs<RoundEnd.Failed>(here.sync())
        here.signsOut()
        var pushes = 0
        server.delivery = { arrive -> if (++pushes == 1) arrive() else lost }
        assertIs<RoundEnd.Failed>(here.sync())
        server.delivery = { arrive -> arrive() }

        assertEquals(SyncAnswer.Behind, land())

        here.syncs()
        there.syncs()
        assertEquals(text("edited here"), there.store.parts[fact])
    }

    @Test
    fun aFullAccountStillTakesThePhoneBack() = runTest {
        bothHold(listOf(fact))
        here.add(listOf(other))
        server.delivery = { lost }
        assertIs<RoundEnd.Failed>(here.sync())
        here.signsOut()
        server.delivery = { SyncAnswer.Full }

        assertEquals(RoundEnd.Full, here.sync())

        assertEquals(false, marks().signedOut)
        assertEquals(setOf(fact, other), here.store.parts.keys)
    }
}
