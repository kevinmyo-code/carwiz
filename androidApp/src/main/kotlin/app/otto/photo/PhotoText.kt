package app.otto.photo

import android.net.Uri

class PhotoText(val lines: List<String>, val problem: PhotoTextProblem? = null)

enum class PhotoTextProblem {
    NothingFound,
    NotReady,
    Unreadable,
    NoPhotoApp,
    CameraRefused,
}

fun interface PhotoTextReader {
    suspend fun read(source: Uri): PhotoText
}
