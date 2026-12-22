package app.otto.voice

import app.otto.sync.Arriving
import app.otto.sync.PartKey
import app.otto.sync.Parts
import app.otto.sync.PartsChange
import app.otto.sync.SyncMarks
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.serialization.json.Json

val someMarks = SyncMarks(account = "user-1", keyId = "key-1", build = "build-1", head = 7, seen = mapOf("record-1" to "digest-1"))

class MemoryPhone(val file: FakeMemoryFile = FakeMemoryFile(), writes: MemoryFile = file, val cars: FakeAccountCars = FakeAccountCars(), var now: Instant = today) {
    val lines = mutableListOf<String>()
    val copy = FakeUnreadableCopy()
    private val log = VoiceLog { lines += it }
    val book = MemoryBook(writes, copy, { now }, log)
    val synced = SyncedMemory(book, cars, log)

    fun reopened() = MemoryPhone(file, cars = cars, now = now)

    suspend fun store(): MemoryStore = assertNotNull(book.kept())

    suspend fun parts(): Parts = assertNotNull(synced.read()).parts

    suspend fun texts(): Map<PartKey, String> = parts().mapValues { it.value.toString() }

    suspend fun marks(): SyncMarks? = assertNotNull(synced.read()).marks

    suspend fun take(put: Parts = emptyMap(), remove: Set<PartKey> = emptySet(), marks: SyncMarks? = someMarks, alsoOnTheAccount: Set<PartKey> = emptySet()): Boolean =
        synced.update(Arriving(put) { it in put || it in alsoOnTheAccount }) { PartsChange(put, remove) { marks } } != null

    suspend fun hears(call: Instant, vararg changes: MemoryChange, note: String = "Talked", profile: List<ProfileAnswer> = emptyList(), car: PastCallCar = PastCallCar.Own(gtiId)) {
        val said = aCall(call).copy(garageCar = car, lines = List(2) { PastLine.Said(TranscriptLine.Who.User, "It shakes above sixty", it.seconds) })
        book.track(said)
        book.distilled(said, Distilled.Changes(note, changes.toList(), profile = profile)) { true }
    }
}

fun phoneHolding(store: MemoryStore, marks: SyncMarks? = null, cars: FakeAccountCars = FakeAccountCars(), now: Instant = today) =
    MemoryPhone(FakeMemoryFile(Json.encodeToString(MemoryRecord.of(store, marks))), cars = cars, now = now)

fun memoryOf(vararg memories: Remembered, ledger: Map<Instant, DistillState> = emptyMap()) = MemoryStore(memories.asList(), emptyList(), ledger)

fun factKey(id: String) = PartKey(listOf("fact", id))

fun noteKeyAt(callMs: Long) = PartKey(listOf("note", callMs.toString()))

fun traitKey(slot: String) = PartKey(listOf("trait", slot))

fun deletedCallKey(callMs: Long) = PartKey(listOf("deletedCall", callMs.toString()))

fun forgottenKey(forgotten: PartKey) = PartKey(listOf("forgotten") + forgotten.names)

val forgotEverythingKey = PartKey(listOf("forgotEverything"))

fun broughtKey(joined: Instant) = PartKey(listOf("brought", joined.toEpochMilliseconds().toString()))

fun jsonParts(vararg texts: Pair<PartKey, String>): Parts = texts.associate { (key, text) -> key to Json.parseToJsonElement(text) }
