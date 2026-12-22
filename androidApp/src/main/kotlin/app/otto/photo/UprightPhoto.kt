package app.otto.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.InputStream

internal fun uprightPhoto(mostLongEdge: Int, open: () -> InputStream?): Bitmap {
    val stream = { checkNotNull(open()) { "the photo could not be opened" } }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    stream().use { BitmapFactory.decodeStream(it, null, bounds) }
    check(bounds.outWidth > 0 && bounds.outHeight > 0) { "the picked file is not an image" }
    val sampled = BitmapFactory.Options().apply { inSampleSize = sampleFor(maxOf(bounds.outWidth, bounds.outHeight), mostLongEdge) }
    val decoded = checkNotNull(stream().use { BitmapFactory.decodeStream(it, null, sampled) }) { "the photo did not decode" }
    return decoded.upright(mostLongEdge, stream().use { ExifInterface(it) })
}

private fun sampleFor(longEdge: Int, mostLongEdge: Int): Int {
    var sample = 1
    while (longEdge / (sample * 2) >= mostLongEdge) sample *= 2
    return sample
}

private fun Bitmap.upright(mostLongEdge: Int, exif: ExifInterface): Bitmap {
    val scale = minOf(1f, mostLongEdge.toFloat() / maxOf(width, height))
    val mirror = if (exif.isFlipped) -1f else 1f
    val matrix = Matrix().apply {
        postScale(scale * mirror, scale)
        postRotate(exif.rotationDegrees.toFloat())
    }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}
