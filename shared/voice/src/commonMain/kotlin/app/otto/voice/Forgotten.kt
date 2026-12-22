package app.otto.voice

sealed interface Forgotten {
    val item: MemoryItem

    data class Learned(val memory: Remembered, val at: Int) : Forgotten {
        override val item get() = MemoryItem.Learned(memory.id)
    }

    data class Note(val note: CallNote, val at: Int) : Forgotten {
        override val item get() = MemoryItem.Note(note.call)
    }

    data class Profile(val trait: ProfileTrait) : Forgotten {
        override val item get() = MemoryItem.Profile(trait.answer.slot)
    }
}
