package app.otto.storage

import app.otto.voice.MemoryFile
import app.otto.voice.UnreadableCopy
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher

class MemoryFolder(filesDir: File, work: CoroutineDispatcher) {
    private val folder = File(filesDir, NAME)

    val memory: MemoryFile = FileText(File(folder, "memory.json"), work)
    val unreadable: UnreadableCopy = UnreadableCopyFile(File(folder, "unreadable.json"), work)

    companion object {
        const val NAME = "memory"
    }
}
