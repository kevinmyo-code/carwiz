package app.otto.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BitmapPhotoReaderTest {
    @Test
    fun aLargePhotoIsShrunkToTheLongEdgeCapAsAJpeg() = runTest {
        val photo = reader(png(4000, 3000)).read(Uri.EMPTY)
        assertEquals(PhotoType.Jpeg, photo.type)
        val shrunk = BitmapFactory.decodeByteArray(photo.bytes, 0, photo.bytes.size)
        assertEquals(Photo.LONG_EDGE_PX to 1200, shrunk.width to shrunk.height)
    }

    @Test
    fun aSmallPhotoKeepsItsSize() = runTest {
        val photo = reader(png(64, 48)).read(Uri.EMPTY)
        val kept = BitmapFactory.decodeByteArray(photo.bytes, 0, photo.bytes.size)
        assertEquals(64 to 48, kept.width to kept.height)
    }

    @Test
    fun aTransposedPhotoIsFlippedAndTurnedUpright() = runTest {
        val photo = reader(jpegWithOrientation(ExifInterface.ORIENTATION_TRANSPOSE)).read(Uri.EMPTY)
        val upright = BitmapFactory.decodeByteArray(photo.bytes, 0, photo.bytes.size)
        assertEquals(20 to 40, upright.width to upright.height)
        assertEquals(Color.RED to Color.BLUE, dominant(upright.getPixel(2, 2)) to dominant(upright.getPixel(2, 37)))
    }

    @Test
    fun aRotatedPhotoIsTurnedUprightWithNoFlip() = runTest {
        val photo = reader(jpegWithOrientation(ExifInterface.ORIENTATION_ROTATE_270)).read(Uri.EMPTY)
        val upright = BitmapFactory.decodeByteArray(photo.bytes, 0, photo.bytes.size)
        assertEquals(20 to 40, upright.width to upright.height)
        assertEquals(Color.BLUE to Color.RED, dominant(upright.getPixel(2, 2)) to dominant(upright.getPixel(2, 37)))
    }

    @Test
    fun aFileThatIsNotAnImageFailsLoudly() = runTest {
        assertFailsWith<IllegalStateException> { reader("not a photo".encodeToByteArray()).read(Uri.EMPTY) }
    }

    @Test
    fun aSourceThatCannotBeOpenedFailsLoudly() = runTest {
        assertFailsWith<IllegalStateException> { BitmapPhotoReader({ null }, coroutineContext).read(Uri.EMPTY) }
    }

    private fun kotlinx.coroutines.test.TestScope.reader(bytes: ByteArray) = BitmapPhotoReader({ ByteArrayInputStream(bytes) }, coroutineContext)

    private fun jpegWithOrientation(orientation: Int): ByteArray {
        val leftRedRightBlue = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888)
        Canvas(leftRedRightBlue).apply {
            drawRect(0f, 0f, 20f, 20f, Paint().apply { color = Color.RED })
            drawRect(20f, 0f, 40f, 20f, Paint().apply { color = Color.BLUE })
        }
        val file = File.createTempFile("oriented", ".jpg")
        try {
            file.outputStream().use { leftRedRightBlue.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            ExifInterface(file).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
            return file.readBytes()
        } finally {
            file.delete()
        }
    }

    private fun dominant(pixel: Int): Int = if (Color.red(pixel) > Color.blue(pixel)) Color.RED else Color.BLUE

    private fun png(width: Int, height: Int): ByteArray {
        val out = ByteArrayOutputStream()
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }
}
