package app.otto.sync

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

class SimulatedPhone(private val server: FakeSyncServer, writesWholeNumbersPlainly: Boolean) {
    val store = FakeStore(writesWholeNumbersPlainly = writesWholeNumbersPlainly)

    private val cipher = FakeCipher()
    private val ids = sealOf(server)
    private var build = 1
    private var round = started()

    private fun started(): AccountRound = AccountRound(listOf(store), server, cipher, "build-$build") {}

    fun restart(updated: Boolean) {
        if (updated) build++
        round = started()
    }

    internal suspend fun sync(): RoundEnd = round.run()

    suspend fun waiting(): Map<String, String?>? = round.waiting()

    internal fun markOf(key: PartKey): Mark? = store.marks?.seen?.get(ids.id(key))?.let(::Mark)

    fun wordsOf(key: PartKey): List<String> = (store.parts[key] as? JsonObject)?.get("words")?.jsonArray.orEmpty().map { it.jsonPrimitive.content }
}

internal fun sealOf(server: FakeSyncServer) = RecordSeal(FakeCipher(), server.keyBytes, StoreName.Garage)
