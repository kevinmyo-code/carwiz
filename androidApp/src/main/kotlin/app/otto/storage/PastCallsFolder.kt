package app.otto.storage

import app.otto.voice.PastCallsFile
import app.otto.voice.UnreadableCallsCopy
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher

class PastCallsFolder(filesDir: File, work: CoroutineDispatcher) {
    private val folder = File(filesDir, NAME)

    val calls: PastCallsFile = FileText(File(folder, "calls.json"), work)
    val unreadable: UnreadableCallsCopy = UnreadableCallsFile(File(folder, "unreadable.json"), work)

    companion object {
        const val NAME = "past-calls"
    }
}
