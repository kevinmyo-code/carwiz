package app.otto.photo

import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.common.MlKit
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MlKitPhotoTextTest {
    private val context = RuntimeEnvironment.getApplication()
    private val reader = MlKitPhotoText(context)

    private fun file(write: (File) -> Unit): Uri = Uri.fromFile(File(context.cacheDir, "photo").also(write))

    @Test
    fun aPhoneThatCannotRunTheReaderSaysItIsNotReady() {
        MlKit.initialize(context)
        val photo = file { it.outputStream().use { out -> Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, out) } }
        assertEquals(PhotoTextProblem.NotReady, runBlocking { reader.read(photo) }.problem)
    }

    @Test
    fun aFileThatIsNoPhotoSaysSo() {
        assertEquals(PhotoTextProblem.Unreadable, runBlocking { reader.read(file { it.writeText("not a photo") }) }.problem)
        assertEquals(PhotoTextProblem.Unreadable, runBlocking { reader.read(Uri.fromFile(File(context.cacheDir, "deleted.jpg"))) }.problem)
    }
}
