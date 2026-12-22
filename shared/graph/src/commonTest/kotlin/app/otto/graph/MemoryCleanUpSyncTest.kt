package app.otto.graph

import app.otto.voice.MemoryCaps
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryKind
import app.otto.voice.ProfileAnswer
import app.otto.voice.ProfileSlot
import app.otto.voice.RepairBudget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class MemoryCleanUpSyncTest {
    private val cloud = Cloud()
    private val firstCall = now - 10.days

    private suspend fun TestScope.awayAfterHearingTheSame(first: suspend SyncedPhone.() -> Unit): Pair<SyncedPhone, SyncedPhone> {
        val here = SyncedPhone(this, cloud)
        here.signIn()
        here.first()
        aWhilePasses()
        val there = SyncedPhone(this, cloud)
        there.signIn()
        assertEquals(here.memory().memories.toSet(), there.memory().memories.toSet())
        there.putsTheAppAway()
        return here to there
    }

    private fun TestScope.meet(vararg phones: SyncedPhone) = repeat(3) {
        phones.forEach { it.opensTheApp() }
        aWhilePasses()
    }

    @Test
    fun whatALaterCallSaidOutlivesDeletingTheFirstCallOnTheOtherPhone() = runTest {
        val (here, there) = awayAfterHearingTheSame { calls(firstCall) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver")) } }
        there.calls(now - 1.days) { known -> listOf(MemoryChange.Replace(known.single().id, "Lives in Boulder")) }
        here.deletesCall(firstCall)
        aWhilePasses()
        meet(there, here)
        assertEquals(List(2) { listOf("Lives in Boulder") }, listOf(here.facts(), there.facts()))
    }

    @Test
    fun aBudgetGivenInALaterCallOutlivesDeletingTheEarlierCallOnTheOtherPhone() = runTest {
        val (here, there) = awayAfterHearingTheSame { calls(firstCall, profile = listOf(RepairBudget(300))) }
        there.calls(now - 1.days, profile = listOf(RepairBudget(900)))
        here.deletesCall(firstCall)
        aWhilePasses()
        meet(there, here)
        val budgets = listOf(here, there).map { phone -> phone.memory().profile.mapValues { it.value.answer } }
        assertEquals(List(2) { mapOf<ProfileSlot, ProfileAnswer>(ProfileSlot.RepairBudget to RepairBudget(900)) }, budgets)
    }

    @Test
    fun aFactConfirmedOnOnePhoneOutlivesTheFullMemoryOfTheOther() = runTest {
        val (here, there) = awayAfterHearingTheSame {
            repeat(MemoryCaps.USER_FACTS) { number -> calls(now - 100.days + number.days) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Fact number $number")) } }
        }
        there.calls(now - 1.hours) { known -> listOf(MemoryChange.Replace(known.single { it.text == "Fact number 0" }.id, "Fact number 0, still so today")) }
        here.calls(now - 2.days) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, "A new fact")) }
        aWhilePasses()
        meet(there, here)
        assertEquals(here.facts(), there.facts())
        assertEquals(MemoryCaps.USER_FACTS, here.facts().size)
        assertTrue(here.facts().containsAll(listOf("A new fact", "Fact number 0, still so today")), here.facts().toString())
        assertTrue("Fact number 1" !in here.facts(), here.facts().toString())
    }

    @Test
    fun onePhoneAloneKeepsWhatTheLaterCallSaidToo() = runTest {
        val here = SyncedPhone(this, cloud)
        here.calls(firstCall) { listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver")) }
        here.calls(now - 1.days) { known -> listOf(MemoryChange.Replace(known.single().id, "Lives in Boulder")) }
        here.deletesCall(firstCall)
        assertEquals(listOf("Lives in Boulder"), here.facts())
    }
}
