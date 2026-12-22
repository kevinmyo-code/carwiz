package app.otto.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.FileProvider
import app.otto.photo.PhotoText
import app.otto.photo.PhotoTextReader
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.util.ReflectionHelpers

val pickedFromGallery: Uri = Uri.parse("content://gallery/1")

class PhotoApps : ActivityResultRegistryOwner {
    var installed = true
    var takes = true
    var allowsCamera = true
    val shot = File(RuntimeEnvironment.getApplication().cacheDir, "camera/shot.jpg")

    init {
        forgetTheFoldersOfEarlierTests()
    }

    override val activityResultRegistry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
            if (contract is RequestPermission) {
                dispatchResult(requestCode, allowsCamera)
                return
            }
            if (!installed) throw ActivityNotFoundException()
            if (contract is TakePicture && takes) shot.writeText("a photo")
            dispatchResult(requestCode, if (takes) Activity.RESULT_OK else Activity.RESULT_CANCELED, Intent().setData(pickedFromGallery))
        }
    }

    @Composable
    fun Provide(content: @Composable () -> Unit) = CompositionLocalProvider(LocalActivityResultRegistryOwner provides this, content = content)
}

private fun forgetTheFoldersOfEarlierTests() = ReflectionHelpers.getStaticField<MutableMap<*, *>>(FileProvider::class.java, "sCache").clear()

class HeldReader : PhotoTextReader {
    val asked = mutableListOf<Uri>()
    private var answer = CompletableDeferred<PhotoText>()

    override suspend fun read(source: Uri): PhotoText {
        asked += source
        return answer.await()
    }

    fun answers(text: PhotoText) {
        answer.complete(text)
        answer = CompletableDeferred()
    }

    fun answers(vararg lines: String) = answers(PhotoText(lines.toList()))
}

fun thisPhoneHasACamera(has: Boolean = true) =
    shadowOf(RuntimeEnvironment.getApplication().packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, has)
