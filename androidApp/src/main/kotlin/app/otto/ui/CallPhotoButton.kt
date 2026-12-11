package app.otto.ui

import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.otto.photo.BitmapPhotoReader
import app.otto.photo.CameraShot
import app.otto.voice.Photo

@Composable
fun CallPhotoButton(onPhoto: (suspend () -> Photo) -> Unit, modifier: Modifier = Modifier) {
    val activity = checkNotNull(LocalActivity.current) { "the photo button needs an activity" }
    val photos = remember(activity) { BitmapPhotoReader(activity.contentResolver::openInputStream) }
    val shot = remember(activity) { CameraShot(activity) }
    val hasCamera = remember(activity) { activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) onPhoto { shot.readOnce(photos::read) } else shot.delete()
    }
    val pickPhoto = rememberLauncherForActivityResult(PickVisualMedia()) { picked ->
        picked?.let { source -> onPhoto { photos.read(source) } }
    }
    PhotoButton(
        onCamera = if (hasCamera) ({ takePicture.launch(shot.prepare()) }) else null,
        onGallery = { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
        modifier = modifier,
    )
}
