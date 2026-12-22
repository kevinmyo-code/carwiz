package app.otto.sync

import java.io.File
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class RecordSealVectorsTest {
    private class Vector(val store: StoreName, val key: PartKey, val body: JsonElement, val id: String, val digest: String, val plain: String, val sealed: ByteArray)

    private val file = Json.parseToJsonElement(File(checkNotNull(System.getProperty("otto.sync.vectors"))).readText()).jsonObject
    private val userKey = file.text("user_key").hexToByteArray()
    private val cipher = JavaxCipher()
    private val vectors = file.getValue("parts").jsonArray.map { it.jsonObject }.map { part ->
        Vector(
            store = StoreName.entries.single { it.wire == part.text("store") },
            key = PartKey(part.getValue("key").jsonArray.map { it.jsonPrimitive.content }),
            body = part.getValue("body"),
            id = part.text("record_id"),
            digest = part.text("digest"),
            plain = part.text("plain"),
            sealed = Base64.decode(part.text("sealed")),
        )
    }

    private fun JsonObject.text(name: String) = getValue(name).jsonPrimitive.content

    private fun seal(store: StoreName) = RecordSeal(cipher, userKey, store)

    @Test
    fun theTestCipherMakesTheKnownMacs() {
        for (known in file.getValue("macs").jsonArray.map { it.jsonObject }) {
            assertEquals(known.text("mac"), cipher.mac(known.text("key").hexToByteArray(), known.text("data").hexToByteArray()).toHexString(), known.text("why"))
        }
    }

    @Test
    fun recordIdsDigestsAndPlaintextsMatchTheVectors() {
        assertEquals(3, vectors.size)
        for (vector in vectors) {
            val seal = seal(vector.store)
            assertEquals(vector.id, seal.id(vector.key))
            assertEquals(vector.digest, seal.digest(vector.key, vector.body))
            assertEquals(vector.plain, seal.plain(vector.key, vector.body).decodeToString())
        }
    }

    @Test
    fun eachSealedVectorOpensToItsPart() {
        for (vector in vectors) {
            val opened = assertNotNull(seal(vector.store).open(vector.id, vector.sealed))
            assertEquals(vector.key, opened.key)
            assertEquals(vector.body, opened.part)
        }
    }

    @Test
    fun aRecordSealedHereIsTheVersionByteAndWhatTheSealKeyOpens() {
        val sealKey = file.text("seal_key").hexToByteArray()
        for (vector in vectors) {
            val sealed = seal(vector.store).seal(vector.id, vector.plain.encodeToByteArray())

            assertEquals(1, sealed.first())
            assertEquals(vector.sealed.size, sealed.size)
            val context = "otto-sync/1/${vector.store.wire}/${vector.id}".encodeToByteArray()
            assertContentEquals(vector.plain.encodeToByteArray(), cipher.open(sealKey, sealed.copyOfRange(1, sealed.size), context))
        }
    }

    @Test
    fun aRecordMovedToAnotherIdOrStoreDoesNotOpen() {
        val (introduced, car) = vectors
        assertNull(seal(car.store).open(introduced.id, car.sealed))
        assertNull(seal(StoreName.Memory).open(car.id, car.sealed))
    }

    @Test
    fun aRecordWithAnyChangedByteOrAnotherVersionDoesNotOpen() {
        val vector = vectors.first()
        val seal = seal(vector.store)
        for (at in vector.sealed.indices) {
            val changed = vector.sealed.copyOf().also { it[at] = (it[at].toInt() xor 1).toByte() }
            assertNull(seal.open(vector.id, changed), "byte $at")
        }
        assertNull(seal.open(vector.id, vector.sealed.copyOf().also { it[0] = 2 }))
        assertNull(seal.open(vector.id, byteArrayOf()))
        assertNull(seal.open(vector.id, byteArrayOf(1)))
    }

    @Test
    fun aSealedPlaintextThatIsNotThisRecordsPartIsNotUsed() {
        val vector = vectors.first()
        val seal = seal(vector.store)
        val key = """["introduced"]"""
        val wrong = listOf(
            "not json", "[]", "{}", """{"key":$key}""", """{"body":true}""", """{"key":$key,"body":true,"more":1}""",
            """{"key":"introduced","body":true}""", """{"key":[1],"body":true}""", """{"key":["car","1"],"body":true}""",
        )
        for (plain in wrong) assertNull(seal.open(vector.id, seal.seal(vector.id, plain.encodeToByteArray())), plain)
        assertNotNull(seal.open(vector.id, seal.seal(vector.id, """{"key":$key,"body":true}""".encodeToByteArray())))
    }

    @Test
    fun theOrderInWhichAMapWasFilledDoesNotChangeTheDigest() {
        val seal = seal(StoreName.Garage)
        val key = partKey("car", "1")
        val one = Json.parseToJsonElement("""{"b":[{"y":1,"x":2}],"a":{"d":1,"c":2}}""")
        val other = Json.parseToJsonElement("""{"a":{"c":2,"d":1},"b":[{"x":2,"y":1}]}""")

        assertEquals(seal.digest(key, one), seal.digest(key, other))
        assertEquals("""{"key":["car","1"],"body":{"a":{"c":2,"d":1},"b":[{"x":2,"y":1}]}}""", seal.plain(key, one).decodeToString())
    }
}
