package app.otto.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ThumbnailsTest {
    private val photo = Photo(byteArrayOf(1), PhotoType.Jpeg)
    private var decodes = 0
    private val thumbnails = Thumbnails {
        decodes++
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    @Test
    fun aPhotoIsDecodedOnceHoweverOftenItScrollsIntoView() = runTest {
        val first = thumbnails.of(photo)
        val again = thumbnails.of(photo)
        assertEquals(1, decodes)
        assertSame(first, again)
    }

    @Test
    fun aDecodedThumbnailIsReadyBeforeItsBubbleWaits() = runTest {
        assertNull(thumbnails.cached(photo))
        val made = thumbnails.of(photo)
        assertSame(made, thumbnails.cached(photo))
    }
}
