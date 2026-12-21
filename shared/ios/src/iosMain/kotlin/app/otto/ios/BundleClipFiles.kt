package app.otto.ios

import app.otto.voice.ClipFiles
import app.otto.voice.FixedClips
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile

internal class BundleClipFiles : ClipFiles {
    fun path(name: String): String {
        val folder = checkNotNull(NSBundle.mainBundle.resourcePath) { "the app bundle has no resource folder" }
        return "$folder/${FixedClips.FOLDER}/$name"
    }

    override fun read(name: String): ByteArray {
        val path = path(name)
        return checkNotNull(NSData.dataWithContentsOfFile(path)) { "the app bundle has no $path" }.toByteArray()
    }
}
