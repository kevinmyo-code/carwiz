package app.otto.ios

import app.otto.backend.FileTransfers
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.downloadTaskWithRequest
import platform.Foundation.uploadTaskWithRequest
import app.otto.backend.HttpAnswer as BackendAnswer

@OptIn(ExperimentalForeignApi::class)
internal class FoundationFileTransfers : FileTransfers {
    private val session = NSURLSession.sessionWithConfiguration(NSURLSessionConfiguration.ephemeralSessionConfiguration())

    override suspend fun send(file: String, url: String, headers: Map<String, String>): BackendAnswer = suspendCancellableCoroutine { done ->
        val task = session.uploadTaskWithRequest(HttpRequest(url, "PUT", headers, readTimeout = IDLE).toFoundation(), fromFile = NSURL.fileURLWithPath(file)) { body: NSData?, response, error ->
            val status = (response as? NSHTTPURLResponse)?.statusCode?.toInt()
            if (error != null || status == null) done.resumeWithException(TransportFailed(error?.localizedDescription ?: NO_ANSWER))
            else done.resume(BackendAnswer(status, body?.toByteArray()?.decodeToString().orEmpty()))
        }
        done.invokeOnCancellation { task.cancel() }
        task.resume()
    }

    override suspend fun fetch(url: String, headers: Map<String, String>, into: String): Int = suspendCancellableCoroutine { done ->
        val task = session.downloadTaskWithRequest(HttpRequest(url, "GET", headers, readTimeout = IDLE).toFoundation()) { arrived, response, error ->
            val status = (response as? NSHTTPURLResponse)?.statusCode?.toInt()
            if (error != null || status == null || arrived == null) {
                done.resumeWithException(TransportFailed(error?.localizedDescription ?: NO_ANSWER))
            } else {
                try {
                    if (status in OK) moveTo(into, arrived)
                    done.resume(status)
                } catch (e: IllegalStateException) {
                    done.resumeWithException(TransportFailed(e.message ?: "the file was not kept"))
                }
            }
        }
        done.invokeOnCancellation { task.cancel() }
        task.resume()
    }

    private fun moveTo(into: String, arrived: NSURL) {
        removeIfThere(into)
        tried("keeping the fetched file") { NSFileManager.defaultManager.moveItemAtURL(arrived, toURL = NSURL.fileURLWithPath(into), error = it) }
    }

    private companion object {
        val OK = 200..299
        val IDLE = 60.seconds
        const val NO_ANSWER = "no answer"
    }
}
