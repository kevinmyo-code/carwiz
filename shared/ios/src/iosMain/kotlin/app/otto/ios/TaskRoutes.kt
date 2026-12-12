package app.otto.ios

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSURLResponse
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionDataDelegateProtocol
import platform.Foundation.NSURLSessionDataTask
import platform.Foundation.NSURLSessionResponseAllow
import platform.Foundation.NSURLSessionTask
import platform.darwin.NSObject

internal class TaskRoutes : NSObject(), NSURLSessionDataDelegateProtocol {
    private val lock = SynchronizedObject()
    private val listeners = mutableMapOf<ULong, TaskListener>()

    fun add(task: NSURLSessionTask, listener: TaskListener) = synchronized(lock) { listeners[task.taskIdentifier] = listener }

    private fun of(task: NSURLSessionTask): TaskListener? = synchronized(lock) { listeners[task.taskIdentifier] }

    private fun removed(task: NSURLSessionTask): TaskListener? = synchronized(lock) { listeners.remove(task.taskIdentifier) }

    override fun URLSession(
        session: NSURLSession,
        dataTask: NSURLSessionDataTask,
        didReceiveResponse: NSURLResponse,
        completionHandler: (Long) -> Unit,
    ) {
        of(dataTask)?.answered((didReceiveResponse as? NSHTTPURLResponse)?.statusCode?.toInt() ?: NO_STATUS)
        completionHandler(NSURLSessionResponseAllow)
    }

    override fun URLSession(session: NSURLSession, dataTask: NSURLSessionDataTask, didReceiveData: NSData) {
        of(dataTask)?.received(didReceiveData.toByteArray())
    }

    override fun URLSession(session: NSURLSession, task: NSURLSessionTask, didCompleteWithError: NSError?) {
        removed(task)?.finished(didCompleteWithError)
    }

    private companion object {
        const val NO_STATUS = 0
    }
}
