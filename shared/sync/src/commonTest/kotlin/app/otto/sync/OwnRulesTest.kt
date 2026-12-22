package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class OwnRulesTest : TwoPhones() {
    private val old = partKey("fact", "old")
    private val new = partKey("fact", "new")

    @Test
    fun whatAStoresOwnRulesDropLeavesTheAccountInTheSameRound() = runTest {
        here.add(listOf(old))
        here.syncs()
        here.store.ownRules = { it - old }

        here.syncs()

        assertEquals(emptyMap(), server.live(StoreName.Garage))
        assertEquals(emptyMap(), here.waiting())
    }

    @Test
    fun whatAStoresOwnRulesDropOnArrivalLeavesTheAccountToo() = runTest {
        there.add(listOf(old, new))
        there.syncs()
        here.store.ownRules = { it - old }

        here.syncs()

        assertEquals(setOf(new), here.store.parts.keys)
        assertEquals(1, server.live(StoreName.Garage).size)
    }

    @Test
    fun whatAStoresOwnRulesDropNeverGoesUp() = runTest {
        here.add(listOf(old, new))
        here.store.ownRules = { it - old }

        here.syncs()

        assertEquals(listOf(1), server.pushes.map { it.records.size })
        assertEquals(1, server.rows(StoreName.Garage).keys.intersect(listOf(old, new).map(sealOf(server)::id).toSet()).size)
    }

    @Test
    fun aStoresOwnRulesSeeWhatArrivedBeforeTheyDropAnything() = runTest {
        val newestOnly = { parts: Parts -> parts.entries.sortedBy { it.value.toString() }.takeLast(1).associate { it.toPair() } }
        here.store.edit(old, text("1"))
        here.syncs()
        there.syncs()
        there.store.edit(old, text("3"))
        there.syncs()
        here.store.edit(new, text("2"))
        here.store.ownRules = newestOnly

        here.syncs()

        assertEquals(mapOf(old to text("3")), here.store.parts)
    }
}
