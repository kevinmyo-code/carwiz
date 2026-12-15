package app.otto.storage

import app.otto.voice.PastCallsFile
import app.otto.voice.UnreadableCopy
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher

class PastCallsFolder(filesDir: File, work: CoroutineDispatcher) {
    private val folder = File(filesDir, NAME)

    val calls: PastCallsFile = FileText(File(folder, "calls.json"), work)
    val unreadable: UnreadableCopy = UnreadableCopyFile(File(folder, "unreadable.json"), work)

    companion object {
        const val NAME = "past-calls"
    }
}
