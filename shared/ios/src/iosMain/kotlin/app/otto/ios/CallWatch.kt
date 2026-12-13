package app.otto.ios

import kotlinx.coroutines.Job

class CallWatch internal constructor(private val job: Job) {
    fun stop() = job.cancel()
}
