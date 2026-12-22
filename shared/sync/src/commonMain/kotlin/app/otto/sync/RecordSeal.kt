package app.otto.sync

import kotlin.io.encoding.Base64
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal class OpenedPart(val key: PartKey, val part: JsonElement)

internal class RecordSeal(private val cipher: SyncCipher, userKey: ByteArray, private val store: StoreName) {
    private val idKey = subkey(userKey, "ids")
    private val sealKey = subkey(userKey, "seal")
    private val ids = HashMap<PartKey, String>()

    val keyCheck: String = shortMac("$FORMAT/key-check")

    fun id(key: PartKey): String = ids.getOrPut(key) { shortMac("${store.wire}\n${key.compact()}") }

    fun digest(key: PartKey, part: JsonElement): String = shortMac("${store.wire}\n${key.compact()}\n${part.compact()}")

    fun plain(key: PartKey, part: JsonElement): ByteArray = """{"key":${key.compact()},"body":${part.compact()}}""".encodeToByteArray()

    fun seal(id: String, plain: ByteArray): ByteArray = byteArrayOf(VERSION) + cipher.seal(sealKey, plain, context(id))

    fun open(id: String, sealed: ByteArray): OpenedPart? {
        if (sealed.size < OVERHEAD_BYTES || sealed[0] != VERSION) return null
        val plain = cipher.open(sealKey, sealed.copyOfRange(1, sealed.size), context(id)) ?: return null
        return parsed(plain.decodeToString())?.takeIf { id(it.key) == id }
    }

    private fun parsed(plain: String): OpenedPart? {
        val record = try {
            Json.parseToJsonElement(plain) as? JsonObject
        } catch (notJson: SerializationException) {
            null
        }
        if (record?.keys != RECORD_FIELDS) return null
        val names = (record["key"] as? JsonArray)?.map { name -> (name as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null }
        return names?.let { OpenedPart(PartKey(it), record.getValue("body")) }
    }

    private fun shortMac(text: String): String = BASE64.encode(cipher.mac(idKey, text.encodeToByteArray()).copyOf(SHORT_MAC_BYTES))

    private fun subkey(userKey: ByteArray, use: String): ByteArray = cipher.mac(userKey, "$FORMAT/$use".encodeToByteArray() + HKDF_FIRST_BLOCK)

    private fun context(id: String): ByteArray = "$FORMAT/${store.wire}/$id".encodeToByteArray()

    companion object {
        private const val FORMAT = "otto-sync/1"
        private const val VERSION: Byte = 1
        private const val HKDF_FIRST_BLOCK: Byte = 1
        private const val SHORT_MAC_BYTES = 16
        private const val NONCE_BYTES = 12
        private const val TAG_BYTES = 16
        private val RECORD_FIELDS = setOf("key", "body")
        private val BASE64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        const val OVERHEAD_BYTES = 1 + NONCE_BYTES + TAG_BYTES
    }
}
