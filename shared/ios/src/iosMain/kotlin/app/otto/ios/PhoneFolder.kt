package app.otto.ios

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import platform.Foundation.numberWithBool

@OptIn(ExperimentalForeignApi::class)
internal class PhoneFolder(val path: String, private val backedUp: Boolean) {
    fun file(name: String): String = "$path/$name"

    fun ready() {
        tried("creating $path") { NSFileManager.defaultManager.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = it) }
        tried("setting backup of $path to $backedUp") { NSURL.fileURLWithPath(path).setResourceValue(NSNumber.numberWithBool(!backedUp), forKey = NSURLIsExcludedFromBackupKey, error = it) }
    }

    companion object {
        fun backedUp(name: String): PhoneFolder = PhoneFolder(support(name), backedUp = true)

        fun unbackedUp(name: String): PhoneFolder = PhoneFolder(support(name), backedUp = false)

        fun toShare(name: String): PhoneFolder = PhoneFolder("${NSTemporaryDirectory().trimEnd('/')}/$name", backedUp = false)

        private fun support(name: String): String {
            val support = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
            return "$support/$name"
        }
    }
}
