package app.otto.photo

import android.net.Uri
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CameraShotTest {
    private val context = RuntimeEnvironment.getApplication()
    private val shot = CameraShot(context.cacheDir, Uri::fromFile)
    private val cameraDir = File(context.cacheDir, "camera")
    private val aPhoto = Photo(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()), PhotoType.Jpeg)

    @Test
    fun aShotIsDeletedOnceItIsRead() = runTest {
        shot.prepare()
        takePicture()
        assertEquals(aPhoto, shot.readOnce { aPhoto })
        assertEquals(emptyList(), cameraDir.listFiles().orEmpty().toList())
    }

    @Test
    fun aShotIsDeletedEvenWhenItCannotBeRead() = runTest {
        shot.prepare()
        takePicture()
        assertFailsWith<IOException> { shot.readOnce { throw IOException("unreadable") } }
        assertEquals(emptyList(), cameraDir.listFiles().orEmpty().toList())
    }

    @Test
    fun aLeftoverShotCanBeDeletedWithoutAPick() {
        shot.prepare()
        takePicture()
        CameraShot(context.cacheDir, Uri::fromFile).delete()
        assertFalse(cameraDir.listFiles().orEmpty().any())
    }

    private fun takePicture() = File(cameraDir, "shot.jpg").writeBytes(aPhoto.bytes)
}
