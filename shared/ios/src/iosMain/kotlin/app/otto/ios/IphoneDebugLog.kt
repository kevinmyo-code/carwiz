package app.otto.ios

import app.otto.garage.RollingLog
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.obd.logLine
import kotlin.experimental.ExperimentalNativeApi
import kotlin.time.Clock
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillTerminateNotification
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_SEC
import platform.darwin.dispatch_async
import platform.darwin.dispatch_queue_create
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait
import platform.darwin.dispatch_time

internal class IphoneDebugLog(private val kept: RollingLog, private val uploads: DebugLog) : DebugLog {
    private val writer = dispatch_queue_create("app.otto.log", null)

    override fun write(topic: LogTopic, message: String) {
        println("${topic.tag} $message")
        uploads.write(topic, message)
        keep(topic, message)
    }

    fun settleWhenTheAppLeaves() {
        listOf(UIApplicationDidEnterBackgroundNotification, UIApplicationWillTerminateNotification).forEach { leaving ->
            NSNotificationCenter.defaultCenter.addObserverForName(leaving, `object` = null, queue = null) { _ -> settle() }
        }
    }

    @OptIn(ExperimentalNativeApi::class)
    fun crashed(crash: Throwable) {
        keep(LogTopic.Crash, crash::class.qualifiedName ?: "no name")
        crash.getStackTrace().forEach { keep(LogTopic.Crash, it) }
        settle()
    }

    suspend fun exportTo(path: String) = inTurn {
        var text = ByteArray(0)
        kept.oldestFirst { text += it }
        writeBytes(path, text)
    }

    suspend fun clear() = inTurn { kept.clear() }

    private fun keep(topic: LogTopic, message: String) {
        val line = logLine(Clock.System.now(), topic, message)
        dispatch_async(writer) {
            try {
                kept.append(line)
            } catch (e: Exception) {
                println("${LogTopic.Garage.tag} debug log line not kept: ${e.message}")
            }
        }
    }

    private fun settle() {
        val written = dispatch_semaphore_create(0)
        dispatch_async(writer) { dispatch_semaphore_signal(written) }
        dispatch_semaphore_wait(written, dispatch_time(DISPATCH_TIME_NOW, SETTLES_WITHIN_NS))
    }

    private suspend fun <T> inTurn(work: () -> T): T = suspendCancellableCoroutine { done ->
        dispatch_async(writer) { done.resumeWith(runCatching(work)) }
    }

    private companion object {
        val SETTLES_WITHIN_NS = NSEC_PER_SEC.toLong()
    }
}
