package app.otto.sync

import java.io.File
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class AesGcmCipherTest {
    private class SealedVector(val context: ByteArray, val plain: String, val sealed: ByteArray)

    private val file = Json.parseToJsonElement(File(checkNotNull(System.getProperty("otto.sync.vectors"))).readText()).jsonObject
    private val key = file.text("seal_key").hexToByteArray()
    private val vectors = file.getValue("parts").jsonArray.map { it.jsonObject }.map { part ->
        SealedVector(
            context = "otto-sync/1/${part.text("store")}/${part.text("record_id")}".encodeToByteArray(),
            plain = part.text("plain"),
            sealed = Base64.decode(part.text("sealed")).drop(VERSION_BYTES).toByteArray(),
        )
    }
    private val cipher = AesGcmCipher()
    private val context = "otto-sync/1/garage/one".encodeToByteArray()

    private fun JsonObject.text(name: String) = getValue(name).jsonPrimitive.content

    private fun ByteArray.changedAt(at: Int) = copyOf().also { it[at] = (it[at].toInt() xor 1).toByte() }

    @Test
    fun theKnownMacsMatch() {
        val macs = file.getValue("macs").jsonArray.map { it.jsonObject }
        assertEquals(3, macs.size)
        for (known in macs) {
            assertEquals(known.text("mac"), cipher.mac(known.text("key").hexToByteArray(), known.text("data").hexToByteArray()).toHexString(), known.text("why"))
        }
    }

    @Test
    fun eachSealedVectorOpensToItsPlaintext() {
        assertEquals(3, vectors.size)
        for (vector in vectors) assertEquals(vector.plain, assertNotNull(cipher.open(key, vector.sealed, vector.context)).decodeToString())
    }

    @Test
    fun aSealedTextOpensAgainAndIsTheNonceTheTextAndTheTag() {
        for (size in listOf(0, 1, 16, 5_000)) {
            val plain = ByteArray(size) { it.toByte() }
            val sealed = cipher.seal(key, plain, context)

            assertEquals(12 + size + 16, sealed.size)
            assertContentEquals(plain, cipher.open(key, sealed, context))
        }
    }

    @Test
    fun eachSealOfOneTextHasItsOwnNonce() {
        val seals = List(100) { cipher.seal(key, "one".encodeToByteArray(), context) }

        assertEquals(100, seals.map { it.copyOf(12).toHexString() }.toSet().size)
    }

    @Test
    fun aSealedTextWithAnyChangedByteDoesNotOpen() {
        for (vector in vectors) {
            for (at in vector.sealed.indices) assertNull(cipher.open(key, vector.sealed.changedAt(at), vector.context), "byte $at")
        }
    }

    @Test
    fun aSealedTextDoesNotOpenUnderAnotherKeyOrContext() {
        val vector = vectors.first()

        assertNull(cipher.open(key.changedAt(0), vector.sealed, vector.context))
        assertNull(cipher.open(key, vector.sealed, vectors.last().context))
        assertNull(cipher.open(key, vector.sealed, byteArrayOf()))
    }

    @Test
    fun aSealedTextCutShortDoesNotOpen() {
        val sealed = vectors.first().sealed
        for (size in 0..28) assertNull(cipher.open(key, sealed.copyOf(size), vectors.first().context), "$size bytes")
        assertNull(cipher.open(key, sealed.copyOf(sealed.size - 1), vectors.first().context))
    }

    private companion object {
        const val VERSION_BYTES = 1
    }
}
