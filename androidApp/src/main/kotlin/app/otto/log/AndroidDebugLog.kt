package app.otto.log

import android.util.Log
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.obd.logLine
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.time.Clock
import kotlin.time.Instant

class AndroidDebugLog(
    val file: RollingLogFile,
    private val now: () -> Instant = Clock.System::now,
    private val writer: Executor = Executors.newSingleThreadExecutor(),
) : DebugLog {
    override fun write(topic: LogTopic, message: String) {
        Log.d(topic.tag, message)
        val line = logLine(now(), topic, message)
        writer.execute { file.append(line) }
    }
}
