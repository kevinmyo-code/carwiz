package app.otto.voice

sealed interface MemoryShelf {
    data object Loading : MemoryShelf

    data object Unreadable : MemoryShelf

    data class Kept(val store: MemoryStore) : MemoryShelf
}
