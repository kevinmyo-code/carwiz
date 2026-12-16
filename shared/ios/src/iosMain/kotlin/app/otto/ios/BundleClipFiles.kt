package app.otto.ios

import app.otto.voice.ClipFiles
import app.otto.voice.FixedClips
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile

internal object BundleClipFiles : ClipFiles {
    override fun read(name: String): ByteArray {
        val folder = checkNotNull(NSBundle.mainBundle.resourcePath) { "the app bundle has no resource folder" }
        val path = "$folder/${FixedClips.FOLDER}/$name"
        return checkNotNull(NSData.dataWithContentsOfFile(path)) { "the app bundle has no $path" }.toByteArray()
    }
}
