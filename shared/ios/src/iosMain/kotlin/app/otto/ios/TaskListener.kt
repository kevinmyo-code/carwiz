package app.otto.ios

import platform.Foundation.NSError

internal interface TaskListener {
    fun answered(status: Int)

    fun received(bytes: ByteArray)

    fun finished(error: NSError?)
}
