package app.otto.sync

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class SimulatedPhone(private val server: FakeSyncServer, writesWholeNumbersPlainly: Boolean) {
    val store = FakeStore(writesWholeNumbersPlainly = writesWholeNumbersPlainly).apply { ownRules = ::withNewestDraftsOnly }
    var signedIn = true
        private set
    val hasJustSignedIn: Boolean get() = signedIn && store.marks?.signedOut == true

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

    suspend fun signOut() {
        signedIn = false
        round.markSignedOut()
        round.forgetKey()
    }

    fun signIn() {
        signedIn = true
    }

    suspend fun waiting(): Map<String, String?>? = round.waiting()

    fun agreedOn(key: PartKey): Boolean = store.marks?.seen.orEmpty().containsKey(ids.id(key))

    fun hasUnsentEditOf(key: PartKey): Boolean = store.parts[key]?.let { part -> store.marks?.seen?.get(ids.id(key)) != ids.digest(key, part) } == true

    fun agreesWithTheAccountOn(key: PartKey): Boolean = store.marks?.seen?.get(ids.id(key)) == server.parts()[key]?.let { ids.digest(key, it) }

    fun waitsForAnAnswerAbout(key: PartKey): Boolean = store.marks?.unanswered.orEmpty().any { it.records[ids.id(key)] != null }

    fun seenIn(key: PartKey): Set<Int> = store.parts[key]?.edits().orEmpty()
}

internal const val MOST_DRAFTS = 3

internal val PartKey.isDraft: Boolean get() = names.first() == "draft"

private fun withNewestDraftsOnly(parts: Parts): Parts =
    parts - parts.filterKeys { it.isDraft }.entries.sortedByDescending { it.value.edits().max() }.drop(MOST_DRAFTS).map { it.key }.toSet()

internal fun JsonElement.edits(): Set<Int> = jsonObject.getValue("seen").jsonArray.map { it.jsonPrimitive.content.toInt() }.toSet()

internal fun JsonElement.newestEdit(): Int = jsonObject.getValue("number").jsonPrimitive.double.toInt()

internal fun sealOf(server: FakeSyncServer) = RecordSeal(FakeCipher(), server.keyBytes, StoreName.Garage)

internal fun FakeSyncServer.parts(): Parts = live(StoreName.Garage).map { (id, sealed) ->
    checkNotNull(sealOf(this).open(id, sealed)) { "a record that this account's key does not open" }.let { it.key to it.part }
}.toMap()
