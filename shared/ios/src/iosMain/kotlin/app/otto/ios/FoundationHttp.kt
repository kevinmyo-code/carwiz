package app.otto.ios

import app.otto.gemini.GeminiRefusal
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSError
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionWebSocketTask

internal class FoundationHttp {
    private val routes = TaskRoutes()
    private val calls = session(CALL_IDLE_S)
    private val sockets = session(SOCKET_IDLE_S)

    fun lines(request: HttpRequest): Flow<String> = flow {
        val splitter = LineSplitter()
        chunks(request).collect { bytes -> splitter.feed(bytes).forEach { emit(it) } }
        splitter.rest()?.let { emit(it) }
    }

    fun chunks(request: HttpRequest): Flow<ByteArray> = callbackFlow {
        val task = calls.dataTaskWithRequest(request.toFoundation())
        routes.add(
            task,
            object : TaskListener {
                private var refusedWith: Int? = null
                private var refusal = ByteArray(0)

                override fun answered(status: Int) {
                    if (status !in OK) refusedWith = status
                }

                override fun received(bytes: ByteArray) {
                    if (refusedWith == null) trySend(bytes) else refusal = (refusal + bytes).take(GeminiRefusal.BODY_BYTES.toInt()).toByteArray()
                }

                override fun finished(error: NSError?) {
                    val refused = refusedWith
                    if (error != null) {
                        close(TransportFailed(error.localizedDescription))
                    } else if (refused != null) {
                        close(HttpRefused(refused, refusal.decodeToString()))
                    } else {
                        close()
                    }
                }
            },
        )
        task.resume()
        awaitClose { task.cancel() }
    }.buffer(Channel.UNLIMITED)

    suspend fun send(request: HttpRequest): HttpAnswer = suspendCancellableCoroutine { done ->
        val task = calls.dataTaskWithRequest(request.toFoundation())
        routes.add(
            task,
            object : TaskListener {
                private var status = 0
                private var body = ByteArray(0)

                override fun answered(status: Int) {
                    this.status = status
                }

                override fun received(bytes: ByteArray) {
                    body += bytes
                }

                override fun finished(error: NSError?) {
                    if (error != null) done.resumeWithException(TransportFailed(error.localizedDescription))
                    else done.resume(HttpAnswer(status, body.decodeToString()))
                }
            },
        )
        done.invokeOnCancellation { task.cancel() }
        task.resume()
    }

    fun webSocket(request: HttpRequest): NSURLSessionWebSocketTask = sockets.webSocketTaskWithRequest(request.toFoundation())

    private fun session(idleSeconds: Double): NSURLSession {
        val configuration = NSURLSessionConfiguration.defaultSessionConfiguration().apply { timeoutIntervalForRequest = idleSeconds }
        val queue = NSOperationQueue().apply { maxConcurrentOperationCount = 1 }
        return NSURLSession.sessionWithConfiguration(configuration, delegate = routes, delegateQueue = queue)
    }

    private companion object {
        val OK = 200..299
        const val CALL_IDLE_S = 30.0
        const val SOCKET_IDLE_S = 3_600.0
    }
}
