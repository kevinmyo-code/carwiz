package app.otto.voice

class FakeClipLibrary(private val clips: Map<ClipKind, List<Clip>> = recorded) : ClipLibrary {
    override fun variants(kind: ClipKind): List<Clip> = clips[kind].orEmpty()

    companion object {
        val recorded = ClipKind.entries.associateWith { kind -> (1..3).map { Clip("${kind.name.lowercase()}_$it") } }
    }
}
