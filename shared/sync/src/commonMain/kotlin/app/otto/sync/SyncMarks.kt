package app.otto.sync

import kotlinx.serialization.Serializable

@Serializable
data class SyncMarks(
    val account: String,
    val keyId: String = "",
    val build: String = "",
    val head: Long = 0,
    val seen: Map<String, String> = emptyMap(),
    val keyCheck: String = "",
    val phone: String = "",
    val unanswered: List<SentPush> = emptyList(),
    val signedOut: Boolean = false,
) {
    val namesAccount: Boolean get() = account.isNotEmpty()

    companion object {
        val OwnerUnknown = SyncMarks(account = "", signedOut = true)

        fun ofOwner(account: String): SyncMarks = if (account.isEmpty()) OwnerUnknown else SyncMarks(account)
    }
}

@Serializable
data class SentPush(val id: String, val records: Map<String, String?>)
