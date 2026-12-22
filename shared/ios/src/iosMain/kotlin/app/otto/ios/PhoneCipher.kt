package app.otto.ios

import platform.Foundation.NSData

interface PhoneCipher {
    @Throws(Exception::class)
    fun seal(key: NSData, plain: NSData, context: NSData): NSData

    fun open(key: NSData, sealed: NSData, context: NSData): NSData?

    fun mac(key: NSData, data: NSData): NSData
}
