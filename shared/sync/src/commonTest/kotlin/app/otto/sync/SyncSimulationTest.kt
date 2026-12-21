package app.otto.sync

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

class SyncSimulationTest {
    private class Checked(val here: Int, val gone: Int)

    private class World(seed: Int) {
        private val random = Random(seed)
        private val server = FakeSyncServer(pageRecords = random.nextInt(1, 6))
        private val phones = List(random.nextInt(2, 4)) { SimulatedPhone(server, writesWholeNumbersPlainly = it % 2 == 1) }
        private val user = SimulatedUser(phones, accountHolds = { sealOf(server).id(it) in server.live(StoreName.Garage) })
        private var named = 0

        private fun ownerOf(key: PartKey) = phones.first().store.ownerOf(key)

        private fun chance(percent: Int) = random.nextInt(100) < percent

        suspend fun liveThrough(scope: CoroutineScope) = repeat(STEPS) {
            val phone = phones.random(random)
            if (chance(55)) touch(phone) else noisySync(scope, phone)
            if (chance(5)) phone.restart(updated = chance(30))
        }

        private fun touch(phone: SimulatedPhone) {
            val here = phone.store.parts.keys.toList()
            val cars = here.filter { it.names.first() == "car" && ownerOf(it) == null }
            val facts = here.filter { it.names.first() == "fact" }
            val trait = partKey("trait", "${random.nextInt(3)}")
            when (random.nextInt(9)) {
                0, 1 -> user.adds(phone, partKey("fact", "${named++}"), word())
                2 -> user.adds(phone, partKey("car", "${named++}"), word())
                3, 4 -> if (cars.isNotEmpty()) user.adds(phone, PartKey(cars.random(random).names + listOf("scan", "${named++}")), word())
                5 -> user.setsNumber(phone, trait, random.nextInt(4) / 2.0)
                6 -> (facts + cars).randomOrNull(random)?.let { user.adds(phone, it, word()) }
                7 -> here.filter { it !in cars }.randomOrNull(random)?.let { user.deletes(phone, it) }
                8 -> if (chance(40)) cars.randomOrNull(random)?.let { user.deletes(phone, it) }
            }
        }

        private fun word() = "word ${named++}"

        private suspend fun noisySync(scope: CoroutineScope, phone: SimulatedPhone) {
            var until = random.nextInt(1, 6)
            when (random.nextInt(7)) {
                0, 1 -> phone.sync()
                2 -> {
                    server.beforeAnswer = { SyncAnswer.Failed("lost").takeIf { --until == 0 } }
                    phone.sync()
                }
                3 -> {
                    server.refusesPushes = SyncAnswer.Failed("never arrived")
                    phone.sync()
                }
                4 -> {
                    phone.store.beforeUpdate = { phone.store.canSave = --until != 0 }
                    phone.sync()
                    phone.store.beforeUpdate = {}
                    phone.store.canSave = true
                }
                5 -> {
                    val round = scope.launch { phone.sync() }
                    repeat(random.nextInt(25)) { yield() }
                    round.cancelAndJoin()
                }
                6 -> {
                    val rounds = phones.shuffled(random).take(2).map { scope.launch { it.sync() } }
                    repeat(random.nextInt(4)) {
                        repeat(random.nextInt(8)) { yield() }
                        touch(phones.random(random))
                    }
                    rounds.forEach { it.join() }
                }
            }
            server.beforeAnswer = { null }
            server.refusesPushes = null
        }

        suspend fun settleDown(): Checked {
            repeat(2) { phones.forEach { assertEquals(RoundEnd.InStep, it.sync()) } }
            val parts = phones.first().store.parts.mapValues { comparable(it.value) }
            phones.forEach { phone ->
                assertEquals(parts, phone.store.parts.mapValues { comparable(it.value) }, "the phones differ")
                assertEquals(emptyMap(), phone.waiting(), "something waits to go out")
            }
            assertEquals(parts, account(), "the account differs from the phones")
            assertTrue(parts.keys.all { ownerOf(it)?.let(parts::contains) != false }, "a part has no owner")

            val lost = user.mustBeHere(::ownerOf) - parts.keys
            val back = user.mustBeGone(::ownerOf).filter { it in parts }
            assertEquals(emptySet(), lost, "parts were lost")
            assertEquals(emptyList(), back, "deleted parts came back")
            for (key in user.mustBeHere(::ownerOf)) {
                user.wordsOf(key)?.let { assertEquals(it, phones.first().wordsOf(key).toSet(), "an edit of $key was lost") }
            }
            val pushes = server.pushes.size
            phones.forEach { assertEquals(RoundEnd.InStep, it.sync()) }
            assertEquals(pushes, server.pushes.size, "a quiet round pushed")
            return Checked(user.mustBeHere(::ownerOf).size, user.mustBeGone(::ownerOf).size)
        }

        private fun account(): Parts = server.live(StoreName.Garage).map { (id, sealed) ->
            checkNotNull(sealOf(server).open(id, sealed)).let { it.key to comparable(it.part) }
        }.toMap()

        private fun comparable(part: JsonElement): JsonElement =
            (part as JsonObject)["number"]?.let { JsonPrimitive(it.jsonPrimitive.doubleOrNull) } ?: part
    }

    @Test
    fun phonesAndTheAccountAgreeAndLoseNothingOnceTheNoiseStops() = runTest {
        var here = 0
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
            here += checked.here
            gone += checked.gone
        }
        assertTrue(here > SEEDS && gone > SEEDS, "the simulation checked $here parts that must be here and $gone that must be gone")
    }

    private companion object {
        const val SEEDS = 500
        const val STEPS = 60
    }
}
