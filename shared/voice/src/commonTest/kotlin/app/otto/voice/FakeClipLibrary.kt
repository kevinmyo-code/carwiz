package app.otto.voice

fun clip(id: String) = Clip(id, "Otto says $id")

class FakeClipLibrary(private val clips: Map<ClipKind, List<Clip>> = recorded) : ClipLibrary {
    override fun variants(kind: ClipKind): List<Clip> = clips[kind].orEmpty()

    companion object {
        private val quickSounds = AckSound.entries.groupBy({ it.kind }, { Clip("${it.kind.name.lowercase()}_${it.name.lowercase()}", it.words) })
        val recorded = ClipKind.entries.associateWith { kind -> quickSounds[kind] ?: (1..3).map { clip("${kind.name.lowercase()}_$it") } }
        val withoutAcks = FakeClipLibrary(recorded - setOf(ClipKind.Ack, ClipKind.NotedAck, ClipKind.QuestionAck, ClipKind.UpsetAck))
    }
}
