package app.otto.voice

fun clip(id: String) = Clip(id, "Otto says $id")

class FakeClipLibrary(private val clips: Map<ClipKind, List<Clip>> = recorded) : ClipLibrary {
    override fun variants(kind: ClipKind): List<Clip> = clips[kind].orEmpty()

    companion object {
        val recorded = ClipKind.entries.associateWith { kind -> (1..3).map { clip("${kind.name.lowercase()}_$it") } }
        val withoutAcks = FakeClipLibrary(recorded - setOf(ClipKind.Ack, ClipKind.NotedAck, ClipKind.QuestionAck, ClipKind.UpsetAck))
    }
}
