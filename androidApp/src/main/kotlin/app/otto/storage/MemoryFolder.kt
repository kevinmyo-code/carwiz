package app.otto.storage

import app.otto.voice.MemoryFile
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher

class MemoryFolder(filesDir: File, work: CoroutineDispatcher) {
    val memory: MemoryFile = FileText(File(File(filesDir, NAME), "memory.json"), work)

    companion object {
        const val NAME = "memory"
    }
}
