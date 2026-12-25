package app.otto.graph

import app.otto.garage.DriveFiles
import app.otto.garage.SetAside
import app.otto.garage.TextFile
import app.otto.voice.CallDistiller
import app.otto.voice.MemoryFile
import app.otto.voice.PastCallsFile
import app.otto.voice.UnreadableCopy

class PhoneFiles(
    val garage: TextFile,
    val garageSetAside: SetAside,
    val heldAdapter: TextFile,
    val drives: DriveFiles,
    val pastCalls: PastCallsFile,
    val pastCallsUnreadable: UnreadableCopy,
    val memory: MemoryFiles?,
    val crash: TextFile,
    val unsentReports: TextFile,
)

class MemoryFiles(val file: MemoryFile, val unreadable: UnreadableCopy, val distiller: CallDistiller)
