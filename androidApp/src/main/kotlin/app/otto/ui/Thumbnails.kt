package app.otto.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.otto.voice.Photo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Thumbnails(private val decode: (Photo) -> ImageBitmap? = ::thumbnail) {
    private val made = mutableMapOf<Photo, ImageBitmap>()

    fun cached(photo: Photo): ImageBitmap? = made[photo]

    suspend fun of(photo: Photo): ImageBitmap? {
        made[photo]?.let { return it }
        return withContext(Dispatchers.Default) { decode(photo) }?.also { made[photo] = it }
    }
}

private fun thumbnail(photo: Photo): ImageBitmap? {
    val options = BitmapFactory.Options().apply { inSampleSize = THUMBNAIL_SAMPLE }
    return BitmapFactory.decodeByteArray(photo.bytes, 0, photo.bytes.size, options)?.asImageBitmap()
}

private const val THUMBNAIL_SAMPLE = 4
