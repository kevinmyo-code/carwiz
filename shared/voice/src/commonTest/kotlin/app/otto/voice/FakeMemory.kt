package app.otto.voice

class FakeMemory(private val remembered: Recall = remembersOilChanges) : Memory {
    override suspend fun recall(): Recall = remembered
}
