package app.otto.sync

import kotlinx.serialization.Serializable

@Serializable
data class SyncMarks(val account: String, val keyId: String, val build: String, val head: Long, val seen: Map<String, String>)
