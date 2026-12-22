package app.otto.voice

import app.otto.model.CarId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

private class RememberingUser(
    private val random: Random,
    inStep: List<MemoryPhone>,
    private val mostHoursApart: Int = 4,
    private val fillsTheMemory: Boolean = false,
    private val words: Int = Int.MAX_VALUE,
    signedOut: List<MemoryPhone> = emptyList(),
) {
    private val phones = inStep + signedOut
    private val callsOf = phones.associateWith { mutableListOf<Instant>() }
    private val room = mutableMapOf(MemoryKind.AboutUser to MemoryCaps.USER_FACTS, MemoryKind.AboutCar to MemoryCaps.CAR_FACTS, MemoryKind.OpenIssue to MemoryCaps.OPEN_ISSUES)
    val said = WhatTheUserSaid()
    private val saidOnlyOn = signedOut.associateWith { WhatTheUserSaid() }.toMutableMap()
    private var now = today

    suspend fun acts(phone: MemoryPhone) {
        now += random.nextInt(1, mostHoursApart).hours + random.nextInt(1000).milliseconds
        phones.forEach { it.now = now }
        when (random.nextInt(30)) {
            0 -> emptiesTheMemory(phone)
            1, 2, 3 -> itemsOf(phone).randomOrNull(random)?.let { forgets(phone, it) }
            4, 5, 6 -> deletesACall(phone)
            7, 8, 9 -> itemsOf(phone).randomOrNull(random)?.let { forgetsAndUndoes(phone, it) }
            else -> calls(phone)
        }
    }

    fun signsIn(phone: MemoryPhone) = said.joinedBy(assertNotNull(saidOnlyOn.remove(phone)), now)

    private fun saidOn(phone: MemoryPhone) = saidOnlyOn[phone] ?: said

    private suspend fun calls(phone: MemoryPhone) {
        val issue = phone.store().memories.randomOrNull(random)
        val change = when (random.nextInt(4)) {
            0 -> issue?.let { MemoryChange.Mentioned(it.id) }
            1 -> issue?.let { MemoryChange.Replace(it.id, someWords(), askOrNone()) }
            2 -> (issue as? Remembered.OpenIssue)?.takeIf { it.state == IssueState.Open }?.let { MemoryChange.Resolve(it.id) }
            else -> null
        } ?: MemoryChange.Learn(newKind(), someWords(), askOrNone())
        phone.hears(now, change, note = "Note", profile = listOf(ProfileChoice.entries.random(random)), car = PastCallCar.Own(carOf(phone, issue)))
        saidOn(phone).heard(now, phone.store())
        callsOf.getValue(phone) += now
    }

    private fun someWords() = "Fact ${random.nextInt(words)}"

    private fun askOrNone(): String? = "Still so after ${now.toEpochMilliseconds() % 100_000}?".takeIf { random.nextBoolean() }

    private fun newKind(): MemoryKind {
        val kind = MemoryKind.entries.filter { fillsTheMemory || room.getValue(it) > 0 }.random(random)
        room[kind] = room.getValue(kind) - 1
        return kind
    }

    private fun carOf(phone: MemoryPhone, memory: Remembered?): CarId = memory?.car ?: phone.cars.accountNames.keys.firstOrNull() ?: gtiId

    private suspend fun itemsOf(phone: MemoryPhone): List<MemoryItem> {
        val store = phone.store()
        return store.memories.map { MemoryItem.Learned(it.id) } + store.notes.map { MemoryItem.Note(it.call) } + store.profile.keys.map(MemoryItem::Profile)
    }

    private suspend fun forgets(phone: MemoryPhone, item: MemoryItem) {
        assertIs<Forgetting.Forgot>(phone.book.forget(item))
        saidOn(phone).forgot(item, now)
    }

    private suspend fun forgetsAndUndoes(phone: MemoryPhone, item: MemoryItem) {
        val undo = assertIs<Forgetting.Forgot>(phone.book.forget(item)).undo
        assertTrue(phone.book.restore(undo) { true })
    }

    private suspend fun emptiesTheMemory(phone: MemoryPhone) {
        assertTrue(if (random.nextBoolean()) phone.book.forgetEverything() else phone.book.forgetAllCalls())
        saidOn(phone).emptied(now)
    }

    private suspend fun deletesACall(phone: MemoryPhone) {
        val call = callsOf.getValue(phone).randomOrNull(random) ?: return
        phone.book.forgetCall(call)
        saidOn(phone).deleted(call)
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
            inStep(account, phones, "seed $seed at the start")
            val user = RememberingUser(random, phones)
            repeat(8) { round ->
                repeat(random.nextInt(6)) { user.acts(phones.random(random)) }
                if (random.nextBoolean()) account.sync(phones.random(random)) else inStep(account, phones.shuffled(random), "seed $seed round $round")
            }
            inStep(account, phones, "seed $seed")
            user.said.assertAllThere(phones.first().store(), "seed $seed")
        }
    }

    @Test
    fun aPhoneThatSignsInLaterLosesNothingOfItsOwnWhateverTheOthersForgot() = runTest {
        repeat(150) { seed ->
            val random = Random(seed)
            val account = MemoryAccount()
            val phones = phones()
            inStep(account, phones, "seed $seed at the start")
            val new = MemoryPhone(cars = FakeAccountCars(mapOf(CarId("new-gti") to gtiId.value)))
            val user = RememberingUser(random, phones, signedOut = listOf(new))
            val all = phones + new
            repeat(4) {
                repeat(random.nextInt(8)) { user.acts(all.random(random)) }
                account.sync(phones.random(random))
            }
            user.signsIn(new)
            account.sync(new)
            repeat(4) {
                repeat(random.nextInt(4)) { user.acts(all.random(random)) }
                account.sync(all.random(random))
            }
            inStep(account, all.shuffled(random), "seed $seed")
            user.said.assertAllThere(new.store(), "seed $seed")
        }
    }

    @Test
    fun twoPhonesEndTheSameWhileTheMemoryIsFullAndGrowsOldAndHearsTheSameFactTwice() = runTest {
        repeat(20) { seed ->
            val random = Random(seed)
            val account = MemoryAccount()
            val phones = phones()
            inStep(account, phones, "seed $seed at the start")
            val user = RememberingUser(random, phones, mostHoursApart = 24 * 7, fillsTheMemory = true, words = 80)
            repeat(12) { round ->
                repeat(random.nextInt(25)) { user.acts(phones.random(random)) }
                inStep(account, phones.shuffled(random), "seed $seed round $round")
                user.said.assertNothingIsBack(phones.first().store(), "seed $seed round $round")
            }
        }
    }
}
