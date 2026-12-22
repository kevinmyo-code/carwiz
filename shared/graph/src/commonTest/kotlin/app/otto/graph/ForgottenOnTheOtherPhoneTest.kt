package app.otto.graph

import app.otto.voice.MemoryChange
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryKind
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairBudget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ForgottenOnTheOtherPhoneTest {
    private val cloud = Cloud()

    private suspend fun TestScope.signedIn(): SyncedPhone = SyncedPhone(this, cloud).also { it.signIn() }

    private suspend fun SyncedPhone.learns(text: String, daysAgo: Int) = calls(now - daysAgo.days) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, text)) }

    private fun TestScope.meet(vararg phones: SyncedPhone) = repeat(3) {
        phones.forEach { it.opensTheApp() }
        aWhilePasses()
    }

    @Test
    fun wordsOfADeletedCallStayGoneWhenTheOtherPhoneOnlyMentionedTheFact() = runTest {
        val here = signedIn()
        here.learns("Lives in Denver", daysAgo = 20)
        here.calls(now - 10.days) { known -> listOf(MemoryChange.Replace(known.single().id, "Lives in Boulder with Anna")) }
        aWhilePasses()
        val there = signedIn()
        there.putsTheAppAway()
        here.deletesCall(now - 10.days)
        aWhilePasses()
        here.putsTheAppAway()
        there.calls(now - 1.days) { known -> listOf(MemoryChange.Mentioned(known.single().id)) }
        there.opensTheApp()
        aWhilePasses()
        assertEquals(listOf("Lives in Denver"), there.facts(), "while the phone that deleted the call is away")
        assertEquals(listOf("Lives in Denver"), signedIn().facts(), "on a new phone")
        meet(here, there)
        assertEquals(List(2) { listOf("Lives in Denver") }, listOf(here.facts(), there.facts()))
    }

    @Test
    fun forgetEverythingHoldsForACallThatTheOtherPhoneHasNotReadYet() = runTest {
        val (here, there) = List(2) { signedIn() }
        there.readsCalls = false
        there.learns("Lost the job last week", daysAgo = 1)
        there.opensTheApp()
        here.forgetsEverythingItRemembers()
        aWhilePasses()
        there.opensTheApp()
        there.readsCalls = true
        there.calls(now - 1.hours)
        aWhilePasses()
        meet(here, there)
        assertEquals(List(2) { emptyList() }, listOf(here.facts(), there.facts()))
        assertEquals(List(2) { emptySet() }, listOf(here.notes(), there.notes()))
    }

    @Test
    fun forgetEverythingLeavesWhatALaterCallOnTheOtherPhoneSaid() = runTest {
        val here = signedIn()
        here.learns("Lives in Denver", daysAgo = 3)
        here.learns("Works nights", daysAgo = 2)
        aWhilePasses()
        val there = signedIn()
        here.putsTheAppAway()
        here.forgetsEverythingItRemembers()
        there.putsTheAppAway()
        there.calls(now + 10.minutes) { known -> listOf(MemoryChange.Replace(known.single { it.text == "Lives in Denver" }.id, "Lives in Boulder")) }
        meet(here, there)
        assertEquals(List(2) { listOf("Lives in Boulder") }, listOf(here.facts(), there.facts()))
        assertEquals(setOf(now + 10.minutes), here.memory().memories.single().sources)
    }

    @Test
    fun deletingAllCallsForgetsWhatTheOtherPhoneSaidBefore() = runTest {
        val here = signedIn()
        here.learns("Lives in Denver", daysAgo = 3)
        aWhilePasses()
        val there = signedIn()
        there.putsTheAppAway()
        there.calls(now - 1.days, profile = listOf(RepairBudget(900))) { known -> listOf(MemoryChange.Mentioned(known.single().id)) }
        here.deletesAllCalls()
        meet(here, there)
        for (phone in listOf(here, there)) {
            assertEquals(emptyList(), phone.facts())
            assertEquals(emptySet(), phone.notes())
            assertEquals(emptyMap(), phone.memory().profile)
        }
    }

    @Test
    fun aForgottenFactAndAnswerStayGoneWhenTheOtherPhoneSpokeOfThemBefore() = runTest {
        val here = signedIn()
        here.calls(now - 3.days, profile = listOf(RepairBudget(300))) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver")) }
        aWhilePasses()
        val there = signedIn()
        there.putsTheAppAway()
        there.calls(now - 1.days, profile = listOf(RepairBudget(900))) { known -> listOf(MemoryChange.Mentioned(known.single().id)) }
        here.forgets(MemoryItem.Learned(here.memory().memories.single().id))
        here.forgets(MemoryItem.Profile(ProfileSlot.RepairBudget))
        meet(here, there)
        for (phone in listOf(here, there)) {
            assertEquals(emptyList(), phone.facts())
            assertEquals(emptyMap(), phone.memory().profile)
        }
    }

    @Test
    fun undoBringsAFactBackOnBothPhonesAfterTheForgetReachedTheOther() = runTest {
        val here = signedIn()
        here.learns("Lives in Denver", daysAgo = 3)
        aWhilePasses()
        val there = signedIn()
        val forgotten = here.forgets(MemoryItem.Learned(here.memory().memories.single().id))
        meet(here, there)
        assertEquals(emptyList(), there.facts())
        here.undoes(forgotten)
        meet(here, there)
        assertEquals(List(2) { listOf("Lives in Denver") }, listOf(here.facts(), there.facts()))
    }

    @Test
    fun aPhoneEmptiedBeforeItsFirstSignInDoesNotEmptyTheAccount() = runTest {
        val here = signedIn()
        here.learns("Lives in Denver", daysAgo = 3)
        aWhilePasses()
        val new = SyncedPhone(this, cloud)
        new.learns("Works nights", daysAgo = 2)
        new.forgetsEverythingItRemembers()
        new.signIn()
        meet(here, new)
        assertEquals(List(2) { listOf("Lives in Denver") }, listOf(here.facts(), new.facts()))
    }

    @Test
    fun whatOneUserForgotDoesNotEmptyTheAccountOfTheNext() = runTest {
        val alexsPhone = SyncedPhone(this, cloud)
        alexsPhone.signIn(ALEX)
        alexsPhone.learns("Lives in Denver", daysAgo = 3)
        aWhilePasses()
        val handedOver = signedIn()
        handedOver.learns("Works nights", daysAgo = 2)
        handedOver.forgetsEverythingItRemembers()
        aWhilePasses()
        handedOver.signOut()
        handedOver.signIn(ALEX)
        handedOver.sync.addToThisAccount()
        meet(handedOver, alexsPhone)
        assertEquals(List(2) { listOf("Lives in Denver") }, listOf(alexsPhone.facts(), handedOver.facts()))
    }
}
