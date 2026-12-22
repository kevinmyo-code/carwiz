package app.otto.ui

import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.otto.R
import app.otto.photo.MlKitPhotoText
import app.otto.photo.PhotoText
import app.otto.photo.PhotoTextProblem
import app.otto.photo.PhotoTextReader
import app.otto.photo.cameraShot

class TextPhotos(val picks: PhotoPicks, val reading: Boolean)

@Composable
fun rememberPhotoTextReader(): PhotoTextReader {
    val context = LocalContext.current.applicationContext
    return remember(context) { MlKitPhotoText(context) }
}

@Composable
fun rememberTextPhotos(reader: PhotoTextReader, onRead: (PhotoText) -> Unit): TextPhotos {
    val activity = checkNotNull(LocalActivity.current) { "reading a photo needs an activity" }
    val shot = remember(activity) { cameraShot(activity) }
    var source by rememberSaveable { mutableStateOf<Uri?>(null) }
    val latestOnRead by rememberUpdatedState(onRead)
    LaunchedEffect(source) {
        val read = reader.read(source ?: return@LaunchedEffect)
        shot.delete()
        source = null
        latestOnRead(read)
    }
    DisposableEffect(shot) {
        onDispose { if (!activity.isChangingConfigurations) shot.delete() }
    }
    val picks = rememberPhotoSources(
        onShot = { source = it.uri },
        onPicked = { source = it },
        onNoPhotoApp = { latestOnRead(PhotoText(emptyList(), PhotoTextProblem.NoPhotoApp)) },
        onCameraRefused = { latestOnRead(PhotoText(emptyList(), PhotoTextProblem.CameraRefused)) },
    )
    return TextPhotos(picks, reading = source != null)
}

@StringRes
fun PhotoTextProblem.words(@StringRes nothingFound: Int, @StringRes cameraRefused: Int = R.string.call_photo_camera_refused): Int = when (this) {
    PhotoTextProblem.NothingFound -> nothingFound
    PhotoTextProblem.NotReady -> R.string.photo_reader_not_ready
    PhotoTextProblem.Unreadable -> R.string.call_photo_unreadable
    PhotoTextProblem.NoPhotoApp -> R.string.call_photo_no_app
    PhotoTextProblem.CameraRefused -> cameraRefused
}
