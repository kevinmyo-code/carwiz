package app.otto.storage

import app.otto.voice.PastCallsFile
import app.otto.voice.UnreadableCallsCopy
import java.io.File

class PastCallsFolder(filesDir: File) {
    private val folder = File(filesDir, NAME)

    val calls: PastCallsFile = FileText(File(folder, "calls.json"))
    val unreadable: UnreadableCallsCopy = UnreadableCallsFile(File(folder, "unreadable.json"))

    companion object {
        const val NAME = "past-calls"
    }
}
