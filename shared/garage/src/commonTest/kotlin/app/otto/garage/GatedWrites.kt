package app.otto.garage

import kotlinx.coroutines.CompletableDeferred

class GatedWrites(private val file: TextFile) : TextFile by file {
    private var gate: CompletableDeferred<Unit>? = null

    fun hold() {
        gate = CompletableDeferred()
    }

    fun release() {
        gate?.complete(Unit)
        gate = null
    }

    override suspend fun write(text: String) {
        gate?.await()
        file.write(text)
    }
}
