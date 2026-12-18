package app.otto.voice

import kotlin.time.Instant

sealed interface MemoryItem {
    data class Learned(val id: MemoryId) : MemoryItem

    data class Note(val call: Instant) : MemoryItem

    data class Profile(val slot: ProfileSlot) : MemoryItem
}
