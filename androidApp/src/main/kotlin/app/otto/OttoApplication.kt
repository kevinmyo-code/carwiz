package app.otto

import android.app.Application
import app.otto.log.AndroidDebugLog
import app.otto.log.RollingLogFile
import java.io.File

class OttoApplication : Application() {
    val debugLog: AndroidDebugLog by lazy { AndroidDebugLog(RollingLogFile(File(filesDir, "logs"))) }
}
