package app.otto

import android.app.Application
import app.otto.log.AndroidDebugLog
import app.otto.log.RollingLogFile
import app.otto.voice.ClipPicker
import app.otto.voice.VendorWiring
import java.io.File
import kotlin.random.Random

class OttoApplication : Application() {
    val debugLog: AndroidDebugLog by lazy { AndroidDebugLog(RollingLogFile(File(filesDir, "logs"))) }

    val clips: ClipPicker by lazy { ClipPicker(VendorWiring.clips, Random.Default) }
}
