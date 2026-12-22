package app.otto.voice

import app.otto.model.CarId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

private class RememberingUser(private val random: Random, private val phones: List<MemoryPhone>, private val mostHoursApart: Int, private val fillsTheMemory: Boolean) {
    private val callsOf = phones.associateWith { mutableListOf<Instant>() }
    private val room = mutableMapOf(MemoryKind.AboutUser to MemoryCaps.USER_FACTS, MemoryKind.AboutCar to MemoryCaps.CAR_FACTS, MemoryKind.OpenIssue to MemoryCaps.OPEN_ISSUES)
    val learned = mutableSetOf<MemoryId>()
    val touchedByADelete = mutableSetOf<MemoryId>()
    val forgotten = mutableSetOf<MemoryId>()
    val deletedCalls = mutableSetOf<Instant>()
    private var now = today

    suspend fun acts(phone: MemoryPhone) {
        now += random.nextInt(1, mostHoursApart).hours + random.nextInt(1000).milliseconds
        phones.forEach { it.now = now }
        when (random.nextInt(10)) {
            0 -> forgets(phone)
            1 -> deletesACall(phone)
            2 -> forgetsAndUndoes(phone)
            else -> calls(phone)
        }
    }

    private suspend fun calls(phone: MemoryPhone) {
        val issue = phone.store().memories.randomOrNull(random)
        val change = when (random.nextInt(4)) {
            0 -> issue?.let { MemoryChange.Mentioned(it.id) }
            1 -> issue?.let { MemoryChange.Replace(it.id, "Reworded at ${now.toEpochMilliseconds() % 100_000}", askOrNone()) }
            2 -> (issue as? Remembered.OpenIssue)?.takeIf { it.state == IssueState.Open }?.let { MemoryChange.Resolve(it.id) }
            else -> null
        } ?: MemoryChange.Learn(newKind(), "Learned at ${now.toEpochMilliseconds() % 100_000}", askOrNone())
        val before = phone.store().memories.map { it.id }.toSet()
        phone.hears(now, change, note = "Note", profile = listOf(ProfileChoice.entries.random(random)), car = PastCallCar.Own(carOf(phone, issue)))
        learned += phone.store().memories.map { it.id } - before
        callsOf.getValue(phone) += now
    }

    private fun askOrNone(): String? = "Still so after ${now.toEpochMilliseconds() % 100_000}?".takeIf { random.nextBoolean() }

    private fun newKind(): MemoryKind {
        val kind = MemoryKind.entries.filter { fillsTheMemory || room.getValue(it) > 0 }.random(random)
        room[kind] = room.getValue(kind) - 1
        return kind
    }

    private fun carOf(phone: MemoryPhone, memory: Remembered?): CarId = memory?.car ?: phone.cars.accountNames.keys.firstOrNull() ?: gtiId

    private suspend fun forgets(phone: MemoryPhone): Forgotten? {
        val memory = phone.store().memories.randomOrNull(random) ?: return null
        touchedByADelete += memory.id
        forgotten += memory.id
        return (phone.book.forget(MemoryItem.Learned(memory.id)) as Forgetting.Forgot).undo
    }

    private suspend fun forgetsAndUndoes(phone: MemoryPhone) {
        val undo = forgets(phone) as? Forgotten.Learned ?: return
        assertTrue(phone.book.restore(undo) { true })
        forgotten -= undo.memory.id
    }

    private suspend fun deletesACall(phone: MemoryPhone) {
        val call = callsOf.getValue(phone).randomOrNull(random) ?: return
        touchedByADelete += phone.store().memories.filter { call in it.sources }.map { it.id }
        deletedCalls += call
        phone.book.forgetCall(call)
    }
}

class MemoryExchangeTest {
    private fun phones() = listOf(MemoryPhone(), MemoryPhone(cars = FakeAccountCars(mapOf(CarId("other-gti") to gtiId.value))))

    private suspend fun inStep(account: MemoryAccount, phones: List<MemoryPhone>, what: String) {
        repeat(3) { account.sync(*phones.toTypedArray()) }
        phones.forEach {
            assertEquals(account.parts, it.parts(), what)
            assertEquals(account.parts, it.reopened().parts(), "$what after a restart")
        }
    }

    @Test
    fun twoPhonesEndTheSameLoseNothingAndBringNothingBack() = runTest {
        repeat(150) { seed ->
            val random = Random(seed)
            val account = MemoryAccount()
            val phones = phones()
            val user = RememberingUser(random, phones, mostHoursApart = 4, fillsTheMemory = false)
            repeat(8) { round ->
                repeat(random.nextInt(6)) { user.acts(phones.random(random)) }
                if (random.nextBoolean()) account.sync(phones.random(random)) else inStep(account, phones.shuffled(random), "seed $seed round $round")
            }
            inStep(account, phones, "seed $seed")
            val ids = phones.first().store().memories.map { it.id }.toSet()
            assertEquals(emptySet(), user.learned - user.touchedByADelete - ids, "lost with seed $seed")
            assertEquals(emptySet(), ids.intersect(user.forgotten), "brought back with seed $seed")
            assertTrue(user.deletedCalls.none { call -> phones.first().store().memories.any { call in it.sources } || phones.first().store().notes.any { it.call == call } }, "a deleted call is back with seed $seed")
        }
    }

    @Test
    fun twoPhonesEndTheSameWhileTheMemoryIsFullAndGrowsOld() = runTest {
        repeat(20) { seed ->
            val random = Random(seed)
            val account = MemoryAccount()
            val phones = phones()
            val user = RememberingUser(random, phones, mostHoursApart = 24 * 7, fillsTheMemory = true)
            repeat(12) { round ->
                repeat(random.nextInt(25)) { user.acts(phones.random(random)) }
                inStep(account, phones.shuffled(random), "seed $seed round $round")
            }
        }
    }
}
