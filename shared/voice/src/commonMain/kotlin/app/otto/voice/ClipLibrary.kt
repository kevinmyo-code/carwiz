package app.otto.voice

fun interface ClipLibrary {
    fun variants(kind: ClipKind): List<Clip>
}
