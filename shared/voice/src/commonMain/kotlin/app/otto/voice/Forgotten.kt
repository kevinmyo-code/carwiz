package app.otto.voice

sealed interface Forgotten {
    data class Learned(val memory: Remembered, val at: Int) : Forgotten

    data class Note(val note: CallNote, val at: Int) : Forgotten

    data class Profile(val trait: ProfileTrait) : Forgotten
}
