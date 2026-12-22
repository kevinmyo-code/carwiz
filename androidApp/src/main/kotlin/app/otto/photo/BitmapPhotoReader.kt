package app.otto.photo

import android.graphics.Bitmap
import android.net.Uri
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BitmapPhotoReader(private val open: (Uri) -> InputStream?, private val work: CoroutineContext = Dispatchers.IO) : PhotoReader {
    override suspend fun read(source: Uri): Photo = withContext(work) {
        Photo(jpeg(uprightPhoto(Photo.LONG_EDGE_PX) { open(source) }), PhotoType.Jpeg)
    }

    private fun jpeg(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, Photo.JPEG_QUALITY, out)) { "the photo did not compress" }
        return out.toByteArray()
    }
}
