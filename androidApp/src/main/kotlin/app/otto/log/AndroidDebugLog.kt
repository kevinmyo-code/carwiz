package app.otto.log

import android.util.Log
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.obd.logLine
import java.io.IOException
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidDebugLog(
    val file: RollingLogFile,
    private val now: () -> Instant = Clock.System::now,
    private val writer: Executor = Executors.newSingleThreadExecutor(),
    private val uploads: DebugLog = DebugLog.Off,
) : DebugLog {
    override fun write(topic: LogTopic, message: String) {
        Log.d(topic.tag, message)
        uploads.write(topic, message)
        val line = logLine(now(), topic, message)
        writer.execute { keep(line) }
    }

    private fun keep(line: String) {
        try {
            file.append(line)
        } catch (e: IOException) {
            Log.w(LogTopic.Garage.tag, "debug log line not kept: ${e.message}")
        }
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) { FutureTask(file::clear).also(writer::execute).get() }
    }
}
