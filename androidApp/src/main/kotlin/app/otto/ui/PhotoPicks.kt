package app.otto.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.otto.photo.BitmapPhotoReader
import app.otto.photo.CameraShot
import app.otto.photo.cameraShot
import app.otto.voice.Photo

class PhotoPicks(val openCamera: (() -> Boolean)?, val openGallery: () -> Boolean) {
    val onCamera: (() -> Unit)? = openCamera?.let { open -> { open() } }

    val onGallery: () -> Unit = { openGallery() }
}

@Composable
fun rememberPhotoPicks(onChosen: (suspend () -> Photo) -> Unit, onNoPhotoApp: () -> Unit, onCameraRefused: () -> Unit): PhotoPicks {
    val activity = checkNotNull(LocalActivity.current) { "picking a photo needs an activity" }
    val photos = remember(activity) { BitmapPhotoReader(activity.contentResolver::openInputStream) }
    return rememberPhotoSources(
        onShot = { shot -> onChosen { shot.readOnce(photos::read) } },
        onPicked = { picked -> onChosen { photos.read(picked) } },
        onNoPhotoApp,
        onCameraRefused,
    )
}

@Composable
fun rememberPhotoSources(
    onShot: (CameraShot) -> Unit,
    onPicked: (Uri) -> Unit,
    onNoPhotoApp: () -> Unit,
    onCameraRefused: () -> Unit,
): PhotoPicks {
    val activity = checkNotNull(LocalActivity.current) { "picking a photo needs an activity" }
    val shot = remember(activity) { cameraShot(activity) }
    val hasCamera = remember(activity) { activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) onShot(shot) else shot.delete()
    }
    val pickPhoto = rememberLauncherForActivityResult(PickVisualMedia()) { picked ->
        if (picked != null) onPicked(picked)
    }
    val leaveFor = { open: () -> Unit ->
        try {
            open()
            true
        } catch (e: ActivityNotFoundException) {
            onNoPhotoApp()
            false
        }
    }
    val openCamera = { leaveFor { takePicture.launch(shot.prepare()) } }
    val askForCamera = rememberLauncherForActivityResult(RequestPermission()) { granted -> if (granted) openCamera() else onCameraRefused() }
    val askOrOpen = {
        if (activity.cameraAllowed()) {
            openCamera()
        } else {
            askForCamera.launch(Manifest.permission.CAMERA)
            true
        }
    }
    return PhotoPicks(
        openCamera = askOrOpen.takeIf { hasCamera },
        openGallery = { leaveFor { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) } },
    )
}

internal fun Context.cameraAllowed(): Boolean = missing(listOf(Manifest.permission.CAMERA)).isEmpty()
