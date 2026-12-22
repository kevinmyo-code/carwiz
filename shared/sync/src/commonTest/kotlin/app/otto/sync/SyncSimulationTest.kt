package app.otto.sync

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class SyncSimulationTest {
    private class World(seed: Int) {
        private val random = Random(seed)
        private val server = FakeSyncServer(pageRecords = random.nextInt(1, 6))
        private val phones = List(random.nextInt(2, 4)) { SimulatedPhone(server, writesWholeNumbersPlainly = it % 2 == 1) }
        private val user = SimulatedUser(phones, server)
        private val onTheWay = mutableListOf<() -> SyncAnswer<Long>>()
        private var named = 0

        private fun ownerOf(key: PartKey) = phones.first().store.ownerOf(key)

        private fun chance(percent: Int) = random.nextInt(100) < percent

        suspend fun liveThrough(scope: CoroutineScope) = repeat(STEPS) {
            val phone = phones.random(random)
            when {
                chance(55) -> touch(phone)
                !phone.signedIn -> if (chance(50)) phone.signIn()
                chance(12) -> signOut(phone)
                else -> noisySync(scope, phone)
            }
            if (chance(5)) phone.restart(updated = chance(30))
            if (chance(30)) landOne()
        }

        private fun touch(phone: SimulatedPhone) {
            val here = phone.store.parts.keys.toList()
            val cars = here.filter { it.names.first() == "car" && ownerOf(it) == null }
            when (random.nextInt(11)) {
                0, 1 -> user.edits(phone, partKey("fact", "${named++}"))
                2 -> user.edits(phone, partKey("car", "${named++}"))
                3, 4 -> if (cars.isNotEmpty()) user.edits(phone, PartKey(cars.random(random).names + listOf("scan", "${named++}")))
                5 -> user.edits(phone, partKey("trait", "${random.nextInt(3)}"))
                6 -> here.randomOrNull(random)?.let { user.edits(phone, it) }
                7 -> here.filter { it !in cars }.randomOrNull(random)?.let { user.deletes(phone, it) }
                8 -> if (chance(40)) cars.randomOrNull(random)?.let { user.deletes(phone, it) }
                9 -> user.edits(phone, partKey("draft", "${named++}"))
                10 -> touchAStory(phone, here.filter { it.names.first() == "story" })
            }
        }

        private fun touchAStory(phone: SimulatedPhone, stories: List<PartKey>) {
            val story = stories.randomOrNull(random)
            when {
                story == null || chance(30) -> user.edits(phone, partKey("story", "${named++}"))
                chance(50) -> user.edits(phone, story)
                else -> user.deletes(phone, story)
            }
        }

        private suspend fun signOut(phone: SimulatedPhone) {
            if (chance(50)) phone.sync()
            user.signsOut(phone)
            phone.signOut()
        }

        private fun landOne() {
            if (onTheWay.isNotEmpty()) onTheWay.removeAt(random.nextInt(onTheWay.size))()
        }

        private suspend fun noisySync(scope: CoroutineScope, phone: SimulatedPhone) {
            var until = random.nextInt(1, 6)
            when (random.nextInt(10)) {
                0, 1 -> phone.sync()
                2 -> syncWhile(phone) { server.beforeAnswer = { SyncAnswer.Failed("lost").takeIf { --until == 0 } } }
                3 -> syncWhile(phone) { server.delivery = { LOST } }
                4 -> syncWhile(phone) { server.delivery = { arrive -> LOST.also { if (chance(60)) onTheWay += arrive else arrive() } } }
                5 -> syncWhile(phone) { server.delivery = { arrive -> arrive().let { arrive() } } }
                6 -> {
                    phone.store.beforeUpdate = { phone.store.canSave = --until != 0 }
                    phone.sync()
                    phone.store.beforeUpdate = {}
                    phone.store.canSave = true
                }
                7 -> {
                    val round = scope.launch { phone.sync() }
                    repeat(random.nextInt(30)) { yield() }
                    round.cancelAndJoin()
                }
                8 -> {
                    val rounds = phones.filter { it.signedIn }.shuffled(random).take(2).map { scope.launch { it.sync() } }
                    repeat(random.nextInt(4)) {
                        repeat(random.nextInt(8)) { yield() }
                        touch(phones.random(random))
                    }
                    rounds.forEach { it.join() }
                }
                9 -> aPushLandsLate(phone)
            }
        }

        private suspend fun aPushLandsLate(phone: SimulatedPhone) {
            syncWhile(phone) { server.delivery = { arrive -> LOST.also { onTheWay += arrive } } }
            if (chance(30)) {
                signOut(phone)
                repeat(random.nextInt(3)) { touch(phone) }
                phone.signIn()
            }
            if (chance(70)) syncWhile(phone) { server.delivery = { LOST } }
            landOne()
            val other = phones.random(random)
            if (!other.signedIn) return
            other.sync()
            repeat(3) { touch(other) }
            other.sync()
        }

        private suspend fun syncWhile(phone: SimulatedPhone, noise: () -> Unit) {
            noise()
            phone.sync()
            server.beforeAnswer = { null }
            server.delivery = { arrive -> arrive() }
        }

        suspend fun settleDown(): SimulatedUser.Checked {
            while (onTheWay.isNotEmpty()) if (chance(50)) landOne() else onTheWay.removeAt(0)
            phones.forEach { it.signIn() }
            repeat(2) { phones.forEach { assertEquals(RoundEnd.InStep, it.sync()) } }
            val parts = phones.first().store.parts.mapValues { comparable(it.value) }
            phones.forEach { phone ->
                assertEquals(parts, phone.store.parts.mapValues { comparable(it.value) }, "the phones differ")
                assertEquals(emptyMap(), phone.waiting(), "something waits to go out")
            }
            assertEquals(parts, server.parts().mapValues { comparable(it.value) }, "the account differs from the phones")
            assertTrue(parts.keys.all { ownerOf(it)?.let(parts::contains) != false }, "a part has no owner")

            val pushes = server.pushes.size
            phones.forEach { assertEquals(RoundEnd.InStep, it.sync()) }
            assertEquals(pushes, server.pushes.size, "a quiet round pushed")
            return user.check(parts, ::ownerOf)
        }

        private fun comparable(part: JsonElement): JsonElement = JsonObject((part as JsonObject) + ("number" to JsonPrimitive(part.newestEdit())))
    }

    @Test
    fun phonesAndTheAccountAgreeAndNoEditOrDeleteIsUndoneOnceTheNoiseStops() = runTest(timeout = 10.minutes) {
        var kept = 0
        var gone = 0
        for (seed in 1..SEEDS) {
            val checked = try {
                World(seed).run {
                    liveThrough(this@runTest)
                    settleDown()
                }
            } catch (failed: Throwable) {
                throw AssertionError("seed $seed: ${failed.message}", failed)
            }
            kept += checked.kept
            gone += checked.gone
        }
        assertTrue(kept > SEEDS && gone > SEEDS, "the simulation checked $kept parts that must be here and $gone that must be gone")
    }

    private companion object {
        const val SEEDS = 1_000
        const val STEPS = 60
        val LOST = SyncAnswer.Failed("lost")
    }
}
