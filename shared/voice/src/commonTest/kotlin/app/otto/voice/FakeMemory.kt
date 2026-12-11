package app.otto.voice

class FakeMemory(private val remembered: Recall = Recall(listOf("does their own oil changes"), listOf("vibration on the GTI"))) : Memory {
    override suspend fun recall(): Recall = remembered
}
