package app.otto.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UnsentTest {
    private val seal = RecordSeal(FakeCipher(), ByteArray(32), StoreName.Garage)
    private val store = FakeStore()

    private fun record(id: Int, plainBytes: Int) = UnsentRecord("$id", "digest", ByteArray(plainBytes))

    @Test
    fun ownersGoBeforeTheirPartsAndChangesBeforeDeletes() {
        val car = partKey("car", "1")
        val scan = partKey("car", "1", "scan", "1")
        val goneCar = partKey("car", "0")
        val goneScan = partKey("car", "0", "scan", "1")
        val gone = linkedMapOf(goneScan to text("s"), goneCar to text("c"))
        val agreed = gone.entries.associate { (key, part) -> seal.id(key) to seal.digest(key, part) }
        val seen = PullSettling(store, seal, gone, agreed, Arrived(gone, emptySet(), emptySet())).settle().seenAfter(gone)

        val unsent = unsent(store, seal, linkedMapOf(scan to text("s"), car to text("c")), seen)

        assertEquals(listOf(car, scan).map(seal::id), unsent.changed.map { it.id })
        assertEquals(listOf(goneCar, goneScan).map(seal::id), unsent.deleted.map { it.id })
    }

    @Test
    fun aBatchHoldsAtMostAHundredRecords() {
        assertEquals(listOf(100, 100, 50), batches(List(250) { record(it, 1) }).map { it.size })
        assertTrue(batches(emptyList()).isEmpty())
    }

    @Test
    fun aBatchHoldsAtMostAMillionSealedBytes() {
        val batches = batches(List(20) { record(it, 131_072 - 29) })

        assertEquals(listOf(7, 7, 6), batches.map { it.size })
        assertEquals((0 until 20).map { "$it" }, batches.flatten().map { it.id })
    }

    @Test
    fun aPartIsTooLargeOneByteOverTheLimitOfTheBackend() {
        fun sized(id: String) = partKey("fact", id).let { key ->
            val frame = seal.plain(key, text("")).size
            key to { extra: Int -> text("x".repeat(131_072 - 29 - frame + extra)) }
        }
        val (fits, fitting) = sized("1")
        val (tooLarge, over) = sized("2")

        val unsent = unsent(store, seal, mapOf(fits to fitting(0), tooLarge to over(1)), emptyMap())

        assertEquals(listOf(seal.id(fits)), unsent.changed.map { it.id })
        assertEquals(131_072, unsent.changed.single().sealedBytes)
        assertEquals(1, unsent.tooLarge)
    }
}
