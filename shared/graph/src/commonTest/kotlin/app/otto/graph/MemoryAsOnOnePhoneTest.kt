package app.otto.graph

import app.otto.voice.IssueState
import app.otto.voice.MemoryChange
import app.otto.voice.MemoryId
import app.otto.voice.MemoryKind
import app.otto.voice.Remembered
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private sealed interface Step {
    data class Call(val at: Instant, val phone: Int, val change: MemoryChange) : Step

    data class DeletesCall(val at: Instant, val phone: Int) : Step

    data object Syncs : Step
}

private data class KnownFact(val words: String, val saidInFull: Boolean, val open: Boolean?, val from: Set<Instant>)

private fun known(memories: List<Remembered>): Map<MemoryId, KnownFact> = memories.associate { memory ->
    memory.id to KnownFact(memory.text, memory.wordings.any { it.wordsChanged }, (memory as? Remembered.OpenIssue)?.let { it.state == IssueState.Open }, memory.sources)
}

private class OnePhoneMemory(val facts: Map<MemoryId, KnownFact>, private val resolvedAgain: Set<Instant>) {
    fun isAsOnTwo(shared: Map<MemoryId, KnownFact>): Boolean = facts.keys == shared.keys && facts.all { (id, alone) -> isAsOnTwo(alone, shared.getValue(id)) }

    private fun isAsOnTwo(alone: KnownFact, shared: KnownFact): Boolean {
        val onlyMentioned = !alone.saidInFull && !shared.saidInFull
        val resolvedOnBothPhones = shared.from.any(resolvedAgain::contains)
        return alone.from == shared.from - resolvedAgain &&
            (alone.words == shared.words || onlyMentioned) &&
            (alone.open == shared.open || resolvedOnBothPhones)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MemoryAsOnOnePhoneTest {
    private class RandomUser(private val random: Random, private val phones: List<SyncedPhone>) {
        val steps = mutableListOf<Step>()
        private val made = phones.map { mutableListOf<Instant>() }
        private var words = 0

        suspend fun acts(at: Instant, sync: () -> Unit) {
            val phone = random.nextInt(phones.size)
            val memories = phones[phone].memory().memories
            when (random.nextInt(9)) {
                0, 1 -> calls(at, phone, MemoryChange.Learn(listOf(MemoryKind.AboutUser, MemoryKind.OpenIssue).random(random), newWords()))
                2, 3 -> memories.randomOrNull(random)?.let { calls(at, phone, MemoryChange.Replace(it.id, newWords())) }
                4 -> memories.randomOrNull(random)?.let { calls(at, phone, MemoryChange.Mentioned(it.id)) }
                5 -> memories.filterIsInstance<Remembered.OpenIssue>().randomOrNull(random)?.let { calls(at, phone, MemoryChange.Resolve(it.id)) }
                6 -> made[phone].randomOrNull(random)?.let { deletes(it, phone) }
                else -> {
                    steps += Step.Syncs
                    sync()
                }
            }
        }

        private fun newWords() = "Words ${words++}"

        private suspend fun calls(at: Instant, phone: Int, change: MemoryChange) {
            steps += Step.Call(at, phone, change)
            made[phone] += at
            phones[phone].calls(at, gti) { listOf(change) }
        }

        private suspend fun deletes(call: Instant, phone: Int) {
            steps += Step.DeletesCall(call, phone)
            made[phone] -= call
            phones[phone].deletesCall(call)
        }
    }

    private suspend fun TestScope.onTwoPhones(random: Random): Pair<List<Step>, List<Map<MemoryId, KnownFact>>> {
        val cloud = Cloud()
        val phones = List(2) { SyncedPhone(this, cloud) }
        phones[0].change { it.add(gti, "GTI") }
        phones.forEach { it.signIn() }
        meet(phones)
        val user = RandomUser(random, phones)
        repeat(random.nextInt(3, 13)) { number -> user.acts(now - (200 - number).hours) { meet(phones) } }
        meet(phones)
        return user.steps to phones.map { known(it.memory().memories) }
    }

    private fun TestScope.meet(phones: List<SyncedPhone>) = repeat(3) {
        phones.forEach { it.opensTheApp() }
        aWhilePasses()
        phones.forEach { it.putsTheAppAway() }
    }

    private suspend fun TestScope.onOnePhone(steps: List<Step>, deletedOnceHeard: Set<Step>): OnePhoneMemory {
        val phone = SyncedPhone(this, Cloud())
        phone.change { it.add(gti, "GTI") }
        val resolvedAgain = mutableSetOf<Instant>()
        val waiting = mutableListOf<Instant>()
        for (step in steps + Step.Syncs) when (step) {
            is Step.Call -> {
                phone.calls(step.at, gti) { listOf(step.change) }
                if (step.change is MemoryChange.Resolve && phone.memory().memories.none { step.at in it.sources }) resolvedAgain += step.at
            }
            is Step.DeletesCall -> if (step in deletedOnceHeard) waiting += step.at else phone.deletesCall(step.at)
            Step.Syncs -> waiting.onEach { phone.deletesCall(it) }.clear()
        }
        return OnePhoneMemory(known(phone.memory().memories), resolvedAgain)
    }

    private suspend fun TestScope.isAsOnOnePhone(steps: List<Step>, facts: Map<MemoryId, KnownFact>): Boolean =
        subsets(steps.filterIsInstance<Step.DeletesCall>()).any { deletedOnceHeard -> onOnePhone(steps, deletedOnceHeard).isAsOnTwo(facts) }

    private fun <T> subsets(of: List<T>): Sequence<Set<T>> = (0 until (1 shl of.size)).asSequence().map { chosen -> of.filterIndexed { at, _ -> chosen and (1 shl at) != 0 }.toSet() }

    @Test
    fun twoPhonesRememberWhatOnePhoneWouldAfterTheSameCallsAndDeletes() {
        repeat(HISTORIES) { seed ->
            runTest {
                val (steps, phones) = onTwoPhones(Random(seed))
                assertEquals(phones[0], phones[1], "the phones differ with seed $seed after $steps")
                assertTrue(isAsOnOnePhone(steps, phones[0]), "with seed $seed one phone would not remember ${phones[0]} after $steps")
            }
        }
    }

    private companion object {
        const val HISTORIES = 300
    }
}
