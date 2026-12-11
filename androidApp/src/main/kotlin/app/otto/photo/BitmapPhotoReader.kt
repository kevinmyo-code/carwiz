package app.otto.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BitmapPhotoReader(private val open: (Uri) -> InputStream?, private val work: CoroutineContext = Dispatchers.IO) : PhotoReader {
    override suspend fun read(source: Uri): Photo = withContext(work) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        stream(source).use { BitmapFactory.decodeStream(it, null, bounds) }
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "the picked file is not an image" }
        val sampled = BitmapFactory.Options().apply { inSampleSize = sampleFor(maxOf(bounds.outWidth, bounds.outHeight)) }
        val decoded = checkNotNull(stream(source).use { BitmapFactory.decodeStream(it, null, sampled) }) { "the photo did not decode" }
        val turn = stream(source).use { ExifInterface(it).rotation() }
        Photo(jpeg(upright(decoded, turn)), PhotoType.Jpeg)
    }

    private fun stream(source: Uri): InputStream = checkNotNull(open(source)) { "the photo could not be opened" }

    private fun sampleFor(longEdge: Int): Int {
        var sample = 1
        while (longEdge / (sample * 2) >= LONG_EDGE_PX) sample *= 2
        return sample
    }

    private fun upright(bitmap: Bitmap, turn: Float): Bitmap {
        val scale = minOf(1f, LONG_EDGE_PX.toFloat() / maxOf(bitmap.width, bitmap.height))
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(turn)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun jpeg(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) { "the photo did not compress" }
        return out.toByteArray()
    }

    private fun ExifInterface.rotation(): Float = when (getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

    companion object {
        const val LONG_EDGE_PX = 1600
        private const val JPEG_QUALITY = 85
    }
}
