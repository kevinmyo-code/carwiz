package app.otto.photo

import android.net.Uri
import app.otto.voice.Photo

fun interface PhotoReader {
    suspend fun read(source: Uri): Photo
}
