package app.otto.ui

import android.content.ActivityNotFoundException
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
fun CallPhotoButton(
    onChoosing: () -> Unit,
    onChosen: (suspend () -> Photo) -> Unit,
    onNotChosen: (PhotoTrouble?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = checkNotNull(LocalActivity.current) { "the photo button needs an activity" }
    val photos = remember(activity) { BitmapPhotoReader(activity.contentResolver::openInputStream) }
    val shot = remember(activity) { CameraShot(activity) }
    val hasCamera = remember(activity) { activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) {
            onChosen { shot.readOnce(photos::read) }
        } else {
            shot.delete()
            onNotChosen(null)
        }
    }
    val pickPhoto = rememberLauncherForActivityResult(PickVisualMedia()) { picked ->
        if (picked != null) onChosen { photos.read(picked) } else onNotChosen(null)
    }
    val leaveFor = { open: () -> Unit ->
        onChoosing()
        try {
            open()
        } catch (e: ActivityNotFoundException) {
            onNotChosen(PhotoTrouble.NoPhotoApp)
        }
    }
    PhotoButton(
        onCamera = if (hasCamera) ({ leaveFor { takePicture.launch(shot.prepare()) } }) else null,
        onGallery = { leaveFor { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) } },
        modifier = modifier,
    )
}
