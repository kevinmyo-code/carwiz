package app.otto.ios

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import platform.Foundation.numberWithBool

@OptIn(ExperimentalForeignApi::class)
internal class PhoneFolder(val path: String) {
    fun file(name: String): String = "$path/$name"

    fun ready() {
        tried("creating $path") { NSFileManager.defaultManager.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = it) }
        tried("keeping $path out of backup") { NSURL.fileURLWithPath(path).setResourceValue(NSNumber.numberWithBool(true), forKey = NSURLIsExcludedFromBackupKey, error = it) }
    }

    companion object {
        fun unbackedUp(name: String): PhoneFolder {
            val support = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
            return PhoneFolder("$support/$name")
        }
    }
}
