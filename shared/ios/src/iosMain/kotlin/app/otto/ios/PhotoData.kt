package app.otto.ios

import app.otto.voice.Photo
import platform.Foundation.NSData

fun Photo.data(): NSData = bytes.toNsData()
