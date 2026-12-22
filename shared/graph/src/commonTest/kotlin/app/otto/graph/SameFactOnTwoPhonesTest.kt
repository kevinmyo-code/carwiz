package app.otto.graph

import app.otto.voice.MemoryChange
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SameFactOnTwoPhonesTest {
    private val cloud = Cloud()
    private val fact = MemoryChange.Learn(MemoryKind.AboutUser, "Lives in Denver")

    private fun TestScope.meet(phones: List<SyncedPhone>) = repeat(3) {
        phones.forEach { it.opensTheApp() }
        aWhilePasses()
    }

    private suspend fun TestScope.eachToldBeforeTheSignIn(): List<SyncedPhone> {
        val phones = List(2) { SyncedPhone(this, cloud) }
        phones[0].calls(now - 2.days) { listOf(fact) }
        phones[1].calls(now - 1.days) { listOf(fact) }
        phones.forEach { it.signIn() }
        meet(phones)
        return phones
    }

    @Test
    fun theSameFactToldOnEachPhoneBeforeTheSignInStandsOnce() = runTest {
        val phones = eachToldBeforeTheSignIn()
        assertEquals(List(2) { listOf("Lives in Denver") }, phones.map { it.facts() })
        phones[0].calls(now - 1.hours) { listOf(fact) }
        meet(phones)
        assertEquals(List(2) { listOf("Lives in Denver") }, phones.map { it.facts() })
    }

    @Test
    fun theJoinedFactStaysUntilBothCallsThatToldItAreDeleted() = runTest {
        val phones = eachToldBeforeTheSignIn()
        phones[0].deletesCall(now - 2.days)
        meet(phones)
        assertEquals(List(2) { listOf("Lives in Denver") }, phones.map { it.facts() })
        phones[1].deletesCall(now - 1.days)
        meet(phones)
        assertEquals(List(2) { emptyList() }, phones.map { it.facts() })
    }

    @Test
    fun forgettingTheJoinedFactForgetsBoth() = runTest {
        val phones = eachToldBeforeTheSignIn()
        phones[1].forgets(MemoryItem.Learned(phones[1].memory().memories.single().id))
        meet(phones)
        assertEquals(List(2) { emptyList() }, phones.map { it.facts() })
    }
}
