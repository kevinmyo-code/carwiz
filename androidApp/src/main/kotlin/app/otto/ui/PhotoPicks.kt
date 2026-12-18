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
import app.otto.photo.BitmapPhotoReader
import app.otto.photo.cameraShot
import app.otto.voice.Photo

class PhotoPicks(val onCamera: (() -> Unit)?, val onGallery: () -> Unit)

@Composable
fun rememberPhotoPicks(onChosen: (suspend () -> Photo) -> Unit, onNoPhotoApp: () -> Unit): PhotoPicks {
    val activity = checkNotNull(LocalActivity.current) { "picking a photo needs an activity" }
    val photos = remember(activity) { BitmapPhotoReader(activity.contentResolver::openInputStream) }
    val shot = remember(activity) { cameraShot(activity) }
    val hasCamera = remember(activity) { activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) {
            onChosen { shot.readOnce(photos::read) }
        } else {
            shot.delete()
        }
    }
    val pickPhoto = rememberLauncherForActivityResult(PickVisualMedia()) { picked ->
        if (picked != null) onChosen { photos.read(picked) }
    }
    val leaveFor = { open: () -> Unit ->
        try {
            open()
        } catch (e: ActivityNotFoundException) {
            onNoPhotoApp()
        }
    }
    return PhotoPicks(
        onCamera = if (hasCamera) ({ leaveFor { takePicture.launch(shot.prepare()) } }) else null,
        onGallery = { leaveFor { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) } },
    )
}
