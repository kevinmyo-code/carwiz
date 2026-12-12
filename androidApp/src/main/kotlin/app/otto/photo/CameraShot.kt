package app.otto.photo

import android.content.Context
import android.net.Uri
import app.otto.storage.sharedFileUri
import app.otto.voice.Photo
import java.io.File

class CameraShot(cacheDir: File, private val uriFor: (File) -> Uri) {
    private val file = File(cacheDir, "camera/shot.jpg")

    val uri: Uri get() = uriFor(file)

    fun prepare(): Uri {
        file.parentFile?.mkdirs()
        delete()
        return uri
    }

    suspend fun readOnce(read: suspend (Uri) -> Photo): Photo = try {
        read(uri)
    } finally {
        delete()
    }

    fun delete() {
        file.delete()
    }
}

fun cameraShot(context: Context) = CameraShot(context.cacheDir) { sharedFileUri(context, it) }
