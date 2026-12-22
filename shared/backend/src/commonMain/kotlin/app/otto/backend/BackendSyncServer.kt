package app.otto.backend

import app.otto.sync.AccountKey
import app.otto.sync.SealedRecord
import app.otto.sync.StoreName
import app.otto.sync.SyncAnswer
import app.otto.sync.SyncPage
import app.otto.sync.SyncServer
import kotlin.io.encoding.Base64
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class BackendSyncServer(
    http: Http,
    token: InstallToken,
    backend: String,
    private val requestTimeout: Duration = REQUEST_TIMEOUT,
) : SyncServer {
    private val withInstall = BearerCalls(http, token)

    private val sync = "${backend.trimEnd('/')}/sync"

    override suspend fun key(): SyncAnswer<AccountKey> = ask(HttpRequest(HttpMethod.Post, "$sync/key"), ::accountKey)

    override suspend fun pull(store: StoreName, keyId: String, after: Long): SyncAnswer<SyncPage> =
        ask(HttpRequest(HttpMethod.Get, "$sync/${store.wire}", query = listOf("key_id" to keyId, "after" to after.toString())), ::page)

    override suspend fun push(store: StoreName, keyId: String, after: Long, records: List<SealedRecord>): SyncAnswer<Long> =
        ask(HttpRequest(HttpMethod.Post, "$sync/${store.wire}", json = body(keyId, after, records).toString())) { it.required("head").long }

    private suspend fun <T> ask(request: HttpRequest, read: (JsonObject) -> T): SyncAnswer<T> {
        val answer = try {
            withTimeoutOrNull(requestTimeout) { withInstall.send(request.copy(readTimeout = requestTimeout)) }
                ?: return SyncAnswer.Failed("no answer in $requestTimeout")
        } catch (e: TransportException) {
            return SyncAnswer.Failed("network: ${e::class.simpleName}")
        }
        if (answer.status != OK) return refusal(answer)
        return try {
            SyncAnswer.Done(read(Json.parseToJsonElement(answer.body).jsonObject))
        } catch (unreadable: IllegalArgumentException) {
            SyncAnswer.Failed("the answer could not be read")
        }
    }

    private fun refusal(answer: HttpAnswer): SyncAnswer<Nothing> =
        if (answer.status == BearerHeader.REFUSED) SyncAnswer.SignedOut else REFUSALS[answer.status to errorOf(answer.body)] ?: SyncAnswer.Failed("http_${answer.status}")

    private fun errorOf(body: String): String? = try {
        ((Json.parseToJsonElement(body) as? JsonObject)?.get("error") as? JsonPrimitive)?.contentOrNull
    } catch (notJson: IllegalArgumentException) {
        null
    }

    private fun accountKey(answer: JsonObject): AccountKey {
        val bytes = Base64.decode(answer.text("key"))
        require(bytes.size == KEY_BYTES) { "the key is not $KEY_BYTES bytes" }
        return AccountKey(answer.text("user_id"), answer.text("key_id"), bytes)
    }

    private fun page(answer: JsonObject): SyncPage = SyncPage(
        head = answer.required("head").long,
        more = requireNotNull(answer.required("more").booleanOrNull) { "more is not true or false" },
        records = requireNotNull(answer["records"] as? JsonArray) { "records is missing" }.map { record(it.jsonObject) },
    )

    private fun record(record: JsonObject): SealedRecord =
        SealedRecord(record.text("id"), if (record.required("sealed") is JsonNull) null else Base64.decode(record.text("sealed")))

    private fun body(keyId: String, after: Long, records: List<SealedRecord>): JsonObject = buildJsonObject {
        put("key_id", keyId)
        put("after", after)
        putJsonArray("records") {
            records.forEach { record ->
                addJsonObject {
                    put("id", record.id)
                    put("sealed", record.sealed?.let(Base64::encode))
                }
            }
        }
    }

    private fun JsonObject.required(name: String): JsonPrimitive = requireNotNull(get(name) as? JsonPrimitive) { "$name is missing" }

    private fun JsonObject.text(name: String): String = required(name).also { require(it.isString) { "$name is not text" } }.content

    companion object {
        val REQUEST_TIMEOUT = 60.seconds
        private const val OK = 200
        private const val KEY_BYTES = 32
        private val REFUSALS = mapOf(
            (403 to "not_signed_in") to SyncAnswer.SignedOut,
            (409 to "behind") to SyncAnswer.Behind,
            (409 to "start_over") to SyncAnswer.StartOver,
            (413 to "full") to SyncAnswer.Full,
            (503 to "sync_not_configured") to SyncAnswer.NotSetUp,
        )
    }
}
