package app.otto.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import app.otto.voice.PhotoType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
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
        assertEquals(BitmapPhotoReader.LONG_EDGE_PX to 1200, shrunk.width to shrunk.height)
    }

    @Test
    fun aSmallPhotoKeepsItsSize() = runTest {
        val photo = reader(png(64, 48)).read(Uri.EMPTY)
        val kept = BitmapFactory.decodeByteArray(photo.bytes, 0, photo.bytes.size)
        assertEquals(64 to 48, kept.width to kept.height)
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

    private fun png(width: Int, height: Int): ByteArray {
        val out = ByteArrayOutputStream()
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }
}
