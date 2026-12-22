package app.otto.graph

import app.otto.sync.SyncState
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryKind
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairBudget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OwnNotesAtSignInTest {
    private val cloud = Cloud()

    private suspend fun TestScope.signedInAndCleanedUp() = SyncedPhone(this, cloud).also { phone ->
        phone.signIn()
        phone.learns("Works nights", daysAgo = 60)
        phone.deletesAllCalls()
        aWhilePasses()
    }

    private suspend fun SyncedPhone.callsNotedAndAnswers() = memory().let { memory -> memory.notes.map { it.call }.toSet() to memory.profile.keys }

    private suspend fun assertBothRemember(facts: List<String>, vararg phones: SyncedPhone) = assertEquals(List(2) { facts }, phones.map { it.facts() })

    @Test
    fun anOldCleanUpLeavesWhatTheNextPhoneBrings() = runTest {
        val old = signedInAndCleanedUp()
        val new = SyncedPhone(this, cloud)
        new.calls(now - 40.days, profile = listOf(RepairBudget(900))) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver")) }
        new.learns("Allergic to latex", daysAgo = 2)
        val brought = new.callsNotedAndAnswers()
        assertEquals(setOf(now - 40.days, now - 2.days) to setOf<ProfileSlot>(ProfileSlot.RepairBudget), brought)

        new.signIn()
        meet(old, new)

        assertBothRemember(listOf("Allergic to latex", "Lives in Denver"), old, new)
        for (phone in listOf(old, new)) assertEquals(brought, phone.callsNotedAndAnswers())
    }

    @Test
    fun anOldCleanUpLeavesWhatAHandedOverPhoneBrings() = runTest {
        val old = signedInAndCleanedUp()
        val handedOver = SyncedPhone(this, cloud)
        handedOver.signIn(ALEX)
        handedOver.learns("Lives in Denver", daysAgo = 3)
        aWhilePasses()
        handedOver.signOut()
        handedOver.signIn(SAM)
        assertEquals(SyncState.AnotherAccount, handedOver.sync.state.value)

        handedOver.sync.addToThisAccount()
        meet(old, handedOver)

        assertBothRemember(listOf("Lives in Denver"), old, handedOver)
    }

    @Test
    fun aCleanUpThatReachesTheAccountOnlyAfterTheNextPhoneLeavesWhatItBrought() = runTest {
        val old = SyncedPhone(this, cloud)
        old.signIn()
        old.learns("Works nights", daysAgo = 60)
        aWhilePasses()
        old.install.reached = false
        old.forgetsEverythingItRemembers()
        aWhilePasses()
        val new = SyncedPhone(this, cloud)
        new.learns("Lives in Denver", daysAgo = 3)
        new.signIn()
        assertEquals(listOf("Lives in Denver", "Works nights"), new.facts())

        old.install.reached = true
        meet(old, new)

        assertBothRemember(listOf("Lives in Denver"), old, new)
    }

    @Test
    fun aCleanUpAfterTheNextPhoneSignedInForgetsWhatItBroughtToo() = runTest {
        val old = signedInAndCleanedUp()
        val new = SyncedPhone(this, cloud)
        new.learns("Lives in Denver", daysAgo = 3)
        new.signIn()
        meet(old, new)
        assertBothRemember(listOf("Lives in Denver"), old, new)

        old.forgetsEverythingItRemembers()
        meet(old, new)

        assertBothRemember(emptyList(), old, new)
    }
}
